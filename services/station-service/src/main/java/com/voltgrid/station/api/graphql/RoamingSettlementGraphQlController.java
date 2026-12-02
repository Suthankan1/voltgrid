package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.roaming.RoamingSettlementService;
import com.voltgrid.station.application.roaming.RoamingStore;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.util.List;

/**
 * INT-02 roaming settlement GraphQL surface.
 * Live partner settlement/export stays DISABLED; sandbox CDR reconcile only.
 */
@Controller
public class RoamingSettlementGraphQlController {

    private final RoamingSettlementService roamingSettlementService;
    private final RoamingStore roamingStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public RoamingSettlementGraphQlController(
            RoamingSettlementService roamingSettlementService,
            RoamingStore roamingStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.roamingSettlementService = roamingSettlementService;
        this.roamingStore = roamingStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public RoamingSettlementStatusView roamingSettlementStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return RoamingSettlementStatusView.current();
    }

    @QueryMapping
    public List<RoamingCdrReconcileRecordView> roamingCdrReconcileRecords(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return roamingStore.listByOrganization(org).stream()
                .map(RoamingCdrReconcileRecordView::from)
                .toList();
    }

    @QueryMapping
    public RoamingCdrReconcileRecordView roamingCdrReconcileRecord(
            @Argument String organizationId,
            @Argument String reconcileId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return roamingStore.findById(reconcileId)
                .filter(record -> record.organizationId().equals(org))
                .map(RoamingCdrReconcileRecordView::from)
                .orElse(null);
    }

    @MutationMapping
    public RoamingCdrReconcileRecordView reconcileSandboxRoamingCdr(
            @Argument ReconcileSandboxRoamingCdrInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        return RoamingCdrReconcileRecordView.from(roamingSettlementService.reconcileSandboxCdr(
                org,
                input.partnerPartyId(),
                input.cdrId(),
                input.tariffVersionId(),
                parseAmount(input.expectedAmountLkr(), "expectedAmountLkr"),
                parseAmount(input.partnerAmountLkr(), "partnerAmountLkr")
        ));
    }

    private static BigDecimal parseAmount(String raw, String name) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return new BigDecimal(raw.trim());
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
                    Permission.ORG_READ.name()
            );
        }
        return user.userId();
    }
}
