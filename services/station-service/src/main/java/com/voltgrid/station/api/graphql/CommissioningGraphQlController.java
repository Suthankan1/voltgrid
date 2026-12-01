package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.host.CommissioningActivationGate;
import com.voltgrid.station.application.host.CommissioningCaseService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.host.CommissioningEvidenceType;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * HOST-02 commissioning GraphQL surface.
 * CommercialActivationGate stays unwired; physical/regulatory approval is not claimed.
 */
@Controller
public class CommissioningGraphQlController {

    private final CommissioningCaseService commissioningCaseService;
    private final CommissioningActivationGate commissioningActivationGate;
    private final TenantAuthorizationService tenantAuthorizationService;

    public CommissioningGraphQlController(
            CommissioningCaseService commissioningCaseService,
            CommissioningActivationGate commissioningActivationGate,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.commissioningCaseService = commissioningCaseService;
        this.commissioningActivationGate = commissioningActivationGate;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public CommissioningActivationDecisionView commissioningActivation(
            @Argument String organizationId,
            @Argument String siteId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.SITE_READ);
        return CommissioningActivationDecisionView.from(
                commissioningActivationGate.evaluate(org, siteId)
        );
    }

    @QueryMapping
    public List<CommissioningCaseView> commissioningCaseHistory(
            @Argument String organizationId,
            @Argument String siteId,
            @Argument String caseKey
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.SITE_READ);
        return commissioningCaseService.history(org, siteId, caseKey).stream()
                .map(CommissioningCaseView::from)
                .toList();
    }

    @MutationMapping
    public CommissioningCaseView openCommissioningDraft(@Argument OpenCommissioningDraftInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.SITE_MANAGE);
        String technician = resolveActorOrOverride(org, input.technicianUserId());
        BigDecimal capacity = input.capacityKw() == null ? null : BigDecimal.valueOf(input.capacityKw());
        return CommissioningCaseView.from(commissioningCaseService.openDraft(
                org,
                input.siteId(),
                input.caseKey(),
                capacity,
                technician
        ));
    }

    @MutationMapping
    public CommissioningEvidenceView attachCommissioningEvidence(
            @Argument AttachCommissioningEvidenceInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.SITE_MANAGE);
        String actor = requireCurrentUserId(org);
        return CommissioningEvidenceView.from(commissioningCaseService.attachEvidence(
                input.caseId(),
                parseEvidenceType(input.evidenceType()),
                input.referenceUri(),
                input.contentSha256(),
                actor
        ));
    }

    @MutationMapping
    public CommissioningCaseView submitCommissioningCase(@Argument SubmitCommissioningCaseInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.SITE_MANAGE);
        String actor = requireCurrentUserId(org);
        return CommissioningCaseView.from(commissioningCaseService.submit(input.caseId(), actor));
    }

    @MutationMapping
    public CommissioningCaseView approveCommissioningCase(@Argument ApproveCommissioningCaseInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.SITE_MANAGE);
        String actor = requireCurrentUserId(org);
        Instant expiresAt = parseInstantOrNull(input.expiresAt());
        return CommissioningCaseView.from(commissioningCaseService.approve(input.caseId(), actor, expiresAt));
    }

    @MutationMapping
    public CommissioningCaseView rejectCommissioningCase(@Argument RejectCommissioningCaseInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.SITE_MANAGE);
        String actor = requireCurrentUserId(org);
        return CommissioningCaseView.from(commissioningCaseService.reject(input.caseId(), actor, input.reason()));
    }

    private String resolveActorOrOverride(String organizationId, String overrideUserId) {
        if (overrideUserId != null && !overrideUserId.isBlank()) {
            return overrideUserId.trim();
        }
        return requireCurrentUserId(organizationId);
    }

    private static String requireCurrentUserId(String organizationId) {
        AuthenticatedUser user = SecurityContext.get();
        if (user == null || user.userId() == null || user.userId().isBlank()) {
            throw TenantAccessDeniedException.of(
                    "Authenticated operator required",
                    "ACCESS_DENIED",
                    organizationId,
                    "ORGANIZATION",
                    organizationId,
                    Permission.SITE_MANAGE.name()
            );
        }
        return user.userId();
    }

    private static CommissioningEvidenceType parseEvidenceType(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("evidenceType is required");
        }
        try {
            return CommissioningEvidenceType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported evidenceType: " + raw);
        }
    }

    private static Instant parseInstantOrNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(raw.trim());
        } catch (Exception ex) {
            throw new IllegalArgumentException("expiresAt must be an ISO-8601 instant");
        }
    }
}
