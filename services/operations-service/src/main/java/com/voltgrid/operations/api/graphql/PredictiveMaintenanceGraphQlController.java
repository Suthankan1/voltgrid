package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.BearerTokenContext;
import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.application.maintenance.AnomalyAlertStore;
import com.voltgrid.operations.application.maintenance.PredictiveMaintenanceService;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.domain.maintenance.AnomalyReviewStatus;
import com.voltgrid.operations.domain.maintenance.MaintenanceAnomalyAlert;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * OPS-06 predictive/anomaly maintenance GraphQL surface.
 * AutomatedShutdownMode stays DISABLED; SHADOW alerts never actuate equipment.
 */
@Controller
public class PredictiveMaintenanceGraphQlController {

    private final PredictiveMaintenanceService predictiveMaintenanceService;
    private final AnomalyAlertStore anomalyAlertStore;
    private final DeniedAuditClient deniedAuditClient;
    private final CollectionCursor cursors;

    @Value("${voltgrid.security.require-auth:true}")
    private boolean requireAuth = true;

    public PredictiveMaintenanceGraphQlController(
            PredictiveMaintenanceService predictiveMaintenanceService,
            AnomalyAlertStore anomalyAlertStore,
            DeniedAuditClient deniedAuditClient,
            @Value("${voltgrid.operations.ticket-cursor-key:}") String cursorKey
    ) {
        this.predictiveMaintenanceService = predictiveMaintenanceService;
        this.anomalyAlertStore = anomalyAlertStore;
        this.deniedAuditClient = deniedAuditClient;
        this.cursors = new CollectionCursor(CollectionCursor.Field.MAINTENANCE_ALERT, cursorKey);
    }

    @QueryMapping
    public PredictiveMaintenanceStatusView predictiveMaintenanceStatus(@Argument String organizationId) {
        authorizedOrganization(organizationId, OperationsPermission.MAINTENANCE_READ);
        return PredictiveMaintenanceStatusView.current();
    }

    @QueryMapping
    public List<MaintenanceAnomalyAlertView> maintenanceAnomalyAlerts(@Argument String organizationId) {
        String org = authorizedOrganization(organizationId, OperationsPermission.MAINTENANCE_READ);
        return anomalyAlertStore.listByOrganization(org).stream()
                .map(MaintenanceAnomalyAlertView::from)
                .toList();
    }

    @QueryMapping
    public CollectionCursor.Page<MaintenanceAnomalyAlertView> maintenanceAnomalyAlertConnection(
            @Argument String organizationId, @Argument int first, @Argument String after) {
        String org = authorizedOrganization(organizationId, OperationsPermission.MAINTENANCE_READ);
        return cursors.page(org, first, after, (position, limit) -> anomalyAlertStore.listPage(org, position, limit),
                alert -> new CollectionPosition(alert.createdAt(), alert.id()), MaintenanceAnomalyAlertView::from);
    }

    @QueryMapping
    public MaintenanceAnomalyAlertView maintenanceAnomalyAlert(
            @Argument String alertId,
            @Argument String organizationId
    ) {
        String org = authorizedOrganization(organizationId, OperationsPermission.MAINTENANCE_READ);
        return anomalyAlertStore.findById(alertId)
                .filter(alert -> alert.organizationId().equals(org))
                .map(MaintenanceAnomalyAlertView::from)
                .orElse(null);
    }

    @MutationMapping
    public MaintenanceAnomalyAlertView evaluateStaleTelemetryAnomaly(
            @Argument EvaluateStaleTelemetryAnomalyInput input
    ) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.MAINTENANCE_MANAGE);
        if (input.consecutiveStaleSamples() == null) {
            throw new IllegalArgumentException("consecutiveStaleSamples is required");
        }
        return predictiveMaintenanceService.evaluateStaleTelemetry(
                        org,
                        input.stationId(),
                        input.evseId(),
                        input.consecutiveStaleSamples()
                )
                .map(MaintenanceAnomalyAlertView::from)
                .orElse(null);
    }

    @MutationMapping
    public MaintenanceAnomalyAlertView evaluateRepeatedFaultAnomaly(
            @Argument EvaluateRepeatedFaultAnomalyInput input
    ) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.MAINTENANCE_MANAGE);
        if (input.occurrences() == null) {
            throw new IllegalArgumentException("occurrences is required");
        }
        return predictiveMaintenanceService.evaluateRepeatedFault(
                        org,
                        input.stationId(),
                        input.evseId(),
                        input.faultCode(),
                        input.occurrences()
                )
                .map(MaintenanceAnomalyAlertView::from)
                .orElse(null);
    }

    @MutationMapping
    public MaintenanceAnomalyAlertView reviewMaintenanceAnomalyAlert(
            @Argument ReviewMaintenanceAnomalyAlertInput input
    ) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.MAINTENANCE_MANAGE);
        MaintenanceAnomalyAlert existing = anomalyAlertStore.findById(input.alertId())
                .orElseThrow(() -> new IllegalArgumentException("Alert not found"));
        if (!existing.organizationId().equals(org)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Organization access denied");
        }
        return MaintenanceAnomalyAlertView.from(
                predictiveMaintenanceService.review(input.alertId(), parseReviewStatus(input.reviewStatus()))
        );
    }

    private String authorizedOrganization(String requestedOrganizationId, OperationsPermission permission) {
        AuthenticatedUser user = SecurityContext.get();
        if (user == null) {
            if (requireAuth) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Organization access denied");
            }
            if (requestedOrganizationId == null || requestedOrganizationId.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "organizationId required");
            }
            return requestedOrganizationId;
        }
        if (requestedOrganizationId != null && !requestedOrganizationId.isBlank()
                && !requestedOrganizationId.equals(user.activeOrganizationId())) {
            deniedAuditClient.recordTenantDenial(
                    BearerTokenContext.get(),
                    requestedOrganizationId,
                    "OPS06_PREDICTIVE_MAINTENANCE",
                    "Requested organization does not match active tenant context"
            );
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Organization access denied");
        }
        if (user.activeOrganizationId() == null || user.activeOrganizationId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Organization access denied");
        }
        permission.require(user, deniedAuditClient);
        return user.activeOrganizationId();
    }

    private static AnomalyReviewStatus parseReviewStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("reviewStatus is required");
        }
        try {
            return AnomalyReviewStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported reviewStatus: " + raw);
        }
    }
}
