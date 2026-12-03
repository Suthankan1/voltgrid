package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.BearerTokenContext;
import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.application.sla.SlaAnalyticsService;
import com.voltgrid.operations.application.sla.SlaAnalyticsStore;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import com.voltgrid.operations.domain.sla.SlaMetricType;
import com.voltgrid.operations.domain.sla.SlaObservationWindow;
import com.voltgrid.operations.domain.sla.SlaScopeType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

/**
 * OPS-04 SLA analytics GraphQL surface.
 * PublicUptimeClaimMode stays DISABLED; zero denominator never becomes 100%.
 */
@Controller
public class SlaAnalyticsGraphQlController {

    private final SlaAnalyticsService slaAnalyticsService;
    private final SlaAnalyticsStore slaAnalyticsStore;
    private final DeniedAuditClient deniedAuditClient;
    private final CollectionCursor cursors;

    @Value("${voltgrid.security.require-auth:true}")
    private boolean requireAuth = true;

    public SlaAnalyticsGraphQlController(
            SlaAnalyticsService slaAnalyticsService,
            SlaAnalyticsStore slaAnalyticsStore,
            DeniedAuditClient deniedAuditClient,
            @Value("${voltgrid.operations.ticket-cursor-key:}") String cursorKey
    ) {
        this.slaAnalyticsService = slaAnalyticsService;
        this.slaAnalyticsStore = slaAnalyticsStore;
        this.deniedAuditClient = deniedAuditClient;
        this.cursors = new CollectionCursor(CollectionCursor.Field.SLA_METRIC, cursorKey);
    }

    @QueryMapping
    public SlaAnalyticsStatusView slaAnalyticsStatus(@Argument String organizationId) {
        authorizedOrganization(organizationId, OperationsPermission.SLA_READ);
        return SlaAnalyticsStatusView.current();
    }

    @QueryMapping
    public SlaObservationWindowView slaObservationWindow(
            @Argument String windowId,
            @Argument String organizationId
    ) {
        String org = authorizedOrganization(organizationId, OperationsPermission.SLA_READ);
        return slaAnalyticsStore.findWindow(windowId)
                .filter(window -> window.organizationId().equals(org))
                .map(SlaObservationWindowView::from)
                .orElse(null);
    }

    @QueryMapping
    public List<SlaMetricSnapshotView> slaMetrics(@Argument String organizationId) {
        String org = authorizedOrganization(organizationId, OperationsPermission.SLA_READ);
        return slaAnalyticsStore.listMetrics(org).stream()
                .map(snapshot -> SlaMetricSnapshotView.from(snapshot, slaAnalyticsService))
                .toList();
    }

    @QueryMapping
    public CollectionCursor.Page<SlaMetricSnapshotView> slaMetricConnection(
            @Argument String organizationId, @Argument int first, @Argument String after) {
        String org = authorizedOrganization(organizationId, OperationsPermission.SLA_READ);
        return cursors.page(org, first, after, (position, limit) -> slaAnalyticsStore.listMetricPage(org, position, limit),
                metric -> new CollectionPosition(metric.computedAt(), metric.id()),
                metric -> SlaMetricSnapshotView.from(metric, slaAnalyticsService));
    }

    @MutationMapping
    public SlaObservationWindowView openSlaObservationWindow(
            @Argument OpenSlaObservationWindowInput input
    ) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.SLA_MANAGE);
        SlaObservationWindow window = slaAnalyticsService.openWindow(
                org,
                parseScopeType(input.scopeType()),
                input.scopeId(),
                parseInstant(input.windowStart(), "windowStart"),
                parseInstant(input.windowEnd(), "windowEnd"),
                input.timezone()
        );
        return SlaObservationWindowView.from(window);
    }

    @MutationMapping
    public SlaMetricSnapshotView computeSlaRatioMetric(@Argument ComputeSlaRatioMetricInput input) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.SLA_MANAGE);
        requireOwnedWindow(org, input.windowId());
        if (input.numerator() == null || input.denominator() == null) {
            throw new IllegalArgumentException("numerator and denominator are required");
        }
        return SlaMetricSnapshotView.from(
                slaAnalyticsService.computeRatioMetric(
                        input.windowId(),
                        parseMetricType(input.metricType()),
                        input.numerator().longValue(),
                        input.denominator().longValue(),
                        input.provenance()
                ),
                slaAnalyticsService
        );
    }

    @MutationMapping
    public SlaMetricSnapshotView computeSlaMttr(@Argument ComputeSlaMttrInput input) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.SLA_MANAGE);
        requireOwnedWindow(org, input.windowId());
        if (input.totalRepairSeconds() == null || input.outageCount() == null) {
            throw new IllegalArgumentException("totalRepairSeconds and outageCount are required");
        }
        return SlaMetricSnapshotView.from(
                slaAnalyticsService.computeMttr(
                        input.windowId(),
                        input.totalRepairSeconds().longValue(),
                        input.outageCount().longValue(),
                        input.provenance()
                ),
                slaAnalyticsService
        );
    }

    private void requireOwnedWindow(String organizationId, String windowId) {
        SlaObservationWindow window = slaAnalyticsStore.findWindow(windowId)
                .orElseThrow(() -> new IllegalArgumentException("Window not found"));
        if (!window.organizationId().equals(organizationId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Organization access denied");
        }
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
                    "OPS04_SLA_ANALYTICS",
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

    private static Instant parseInstant(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        try {
            return Instant.parse(raw.trim());
        } catch (Exception ex) {
            throw new IllegalArgumentException(field + " must be an ISO-8601 instant");
        }
    }

    private static SlaScopeType parseScopeType(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("scopeType is required");
        }
        try {
            return SlaScopeType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported scopeType: " + raw);
        }
    }

    private static SlaMetricType parseMetricType(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("metricType is required");
        }
        try {
            return SlaMetricType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported metricType: " + raw);
        }
    }
}
