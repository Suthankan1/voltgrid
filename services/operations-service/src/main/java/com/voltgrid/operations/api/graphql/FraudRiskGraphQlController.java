package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.BearerTokenContext;
import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.application.fraud.FraudEvaluationRequest;
import com.voltgrid.operations.application.fraud.FraudRiskService;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.domain.fraud.FraudReviewDecision;
import com.voltgrid.operations.domain.fraud.FraudSignalType;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ADM-04 fraud/risk GraphQL surface.
 * AdverseActionMode stays DISABLED; flags queue for manual review only.
 */
@Controller
public class FraudRiskGraphQlController {

    private final FraudRiskService fraudRiskService;
    private final DeniedAuditClient deniedAuditClient;
    private final CollectionCursor cursors;

    @Value("${voltgrid.security.require-auth:true}")
    private boolean requireAuth = true;

    public FraudRiskGraphQlController(
            FraudRiskService fraudRiskService,
            DeniedAuditClient deniedAuditClient,
            @Value("${voltgrid.operations.ticket-cursor-key:}") String cursorKey
    ) {
        this.fraudRiskService = fraudRiskService;
        this.deniedAuditClient = deniedAuditClient;
        this.cursors = new CollectionCursor(CollectionCursor.Field.FRAUD_RISK_QUEUE, cursorKey);
    }

    @QueryMapping
    public FraudRiskStatusView fraudRiskStatus(@Argument String organizationId) {
        authorizedOrganization(organizationId, OperationsPermission.FRAUD_READ);
        return FraudRiskStatusView.current();
    }

    @QueryMapping
    public List<FraudRiskFlagView> fraudRiskQueue(
            @Argument String organizationId,
            @Argument Integer first
    ) {
        String org = authorizedOrganization(organizationId, OperationsPermission.FRAUD_READ);
        int limit = first == null ? FraudRiskService.QUEUE_DEFAULT_PAGE_SIZE : first;
        return fraudRiskService.queue(org, limit).stream()
                .map(FraudRiskFlagView::from)
                .toList();
    }

    @QueryMapping
    public CollectionCursor.Page<FraudRiskFlagView> fraudRiskQueueConnection(
            @Argument String organizationId, @Argument int first, @Argument String after) {
        String org = authorizedOrganization(organizationId, OperationsPermission.FRAUD_READ);
        return cursors.page(org, first, after, (position, limit) -> fraudRiskService.queuePage(org, position, limit),
                flag -> new CollectionPosition(flag.createdAt(), flag.id()), FraudRiskFlagView::from);
    }

    @MutationMapping
    public FraudRiskRuleView upsertFraudRiskRule(@Argument UpsertFraudRiskRuleInput input) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.FRAUD_RULE_MANAGE);
        return FraudRiskRuleView.from(fraudRiskService.upsertRule(
                org,
                input.ruleKey(),
                parseSignalType(input.signalType()),
                input.explanationTemplate()
        ));
    }

    @MutationMapping
    public FraudRiskFlagView evaluateFraudRisk(@Argument EvaluateFraudRiskInput input) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.FRAUD_REVIEW);
        boolean retry = Boolean.TRUE.equals(input.idempotentRetry());
        return fraudRiskService.evaluate(new FraudEvaluationRequest(
                        org,
                        parseSignalType(input.signalType()),
                        input.subjectType(),
                        input.subjectId(),
                        input.operationRef(),
                        retry,
                        parseEvidenceEntries(input.evidenceEntries())
                ))
                .map(FraudRiskFlagView::from)
                .orElse(null);
    }

    @MutationMapping
    public FraudRiskFlagView reviewFraudRiskFlag(@Argument ReviewFraudRiskFlagInput input) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.FRAUD_REVIEW);
        AuthenticatedUser user = SecurityContext.get();
        String reviewer = user == null ? "system" : user.userId();
        return FraudRiskFlagView.from(fraudRiskService.review(
                org,
                input.flagId(),
                reviewer,
                parseDecision(input.decision()),
                input.note()
        ));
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
                    "ADM04_FRAUD_RISK",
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

    private static Map<String, String> parseEvidenceEntries(List<String> entries) {
        if (entries == null || entries.isEmpty()) {
            return Map.of();
        }
        Map<String, String> parsed = new LinkedHashMap<>();
        for (String entry : entries) {
            if (entry == null || entry.isBlank()) {
                continue;
            }
            int idx = entry.indexOf('=');
            if (idx <= 0) {
                throw new IllegalArgumentException("evidenceEntries must be key=value strings");
            }
            parsed.put(entry.substring(0, idx).trim(), entry.substring(idx + 1).trim());
        }
        return parsed;
    }

    private static FraudSignalType parseSignalType(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("signalType is required");
        }
        try {
            return FraudSignalType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported signalType: " + raw);
        }
    }

    private static FraudReviewDecision parseDecision(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("decision is required");
        }
        try {
            return FraudReviewDecision.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported decision: " + raw);
        }
    }
}
