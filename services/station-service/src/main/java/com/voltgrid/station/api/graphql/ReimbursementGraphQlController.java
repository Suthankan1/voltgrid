package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.fleet.FleetAccessDeniedException;
import com.voltgrid.station.application.fleet.ReimbursementService;
import com.voltgrid.station.application.fleet.ReimbursementStore;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.fleet.FleetReimbursementClaim;
import com.voltgrid.station.domain.fleet.ReimbursementChargingType;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.time.Instant;
import java.util.List;

/**
 * FLT-03 reimbursement GraphQL surface.
 * Automatic bank/payroll payout stays DISABLED; accounting export only.
 */
@Controller
public class ReimbursementGraphQlController {

    private final ReimbursementService reimbursementService;
    private final ReimbursementStore reimbursementStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public ReimbursementGraphQlController(
            ReimbursementService reimbursementService,
            ReimbursementStore reimbursementStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.reimbursementService = reimbursementService;
        this.reimbursementStore = reimbursementStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public ReimbursementStatusView reimbursementStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return ReimbursementStatusView.current();
    }

    @QueryMapping
    public FleetReimbursementPolicyView fleetReimbursementPolicy(
            @Argument String organizationId,
            @Argument String fleetId,
            @Argument ReimbursementChargingType chargingType
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return reimbursementStore.findActivePolicy(fleetId, chargingType)
                .filter(policy -> policy.organizationId().equals(org))
                .map(FleetReimbursementPolicyView::from)
                .orElse(null);
    }

    @QueryMapping
    public List<FleetReimbursementClaimView> fleetReimbursementClaims(
            @Argument String organizationId,
            @Argument String fleetId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return reimbursementStore.listClaimsByFleet(fleetId).stream()
                .filter(claim -> claim.organizationId().equals(org))
                .map(FleetReimbursementClaimView::from)
                .toList();
    }

    @QueryMapping
    public FleetReimbursementClaimView fleetReimbursementClaim(
            @Argument String organizationId,
            @Argument String claimId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return reimbursementStore.findClaimById(claimId)
                .filter(claim -> claim.organizationId().equals(org))
                .map(FleetReimbursementClaimView::from)
                .orElse(null);
    }

    @MutationMapping
    public FleetReimbursementPolicyView publishReimbursementPolicy(
            @Argument PublishReimbursementPolicyInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        if (input.rateMinorPerKwh() == null || input.rateMinorPerKwh() < 0) {
            throw new IllegalArgumentException("rateMinorPerKwh must be >= 0");
        }
        return FleetReimbursementPolicyView.from(reimbursementService.publishPolicy(
                org,
                input.fleetId(),
                parseChargingType(input.chargingType()),
                input.currency(),
                input.rateMinorPerKwh().longValue(),
                Instant.parse(input.effectiveFrom())
        ));
    }

    @MutationMapping
    public FleetReimbursementClaimView submitReimbursementClaim(
            @Argument SubmitReimbursementClaimInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        if (input.energyWh() == null || input.energyWh() <= 0) {
            throw new IllegalArgumentException("energyWh must be > 0");
        }
        return FleetReimbursementClaimView.from(reimbursementService.submitClaim(
                org,
                input.fleetId(),
                input.driverSubjectId(),
                input.vehicleId(),
                parseChargingType(input.chargingType()),
                input.evidenceRef(),
                input.sessionRef(),
                input.energyWh().longValue()
        ));
    }

    @MutationMapping
    public FleetReimbursementClaimView reviewReimbursementClaim(
            @Argument ReviewReimbursementClaimInput input
    ) {
        return mutateOwnedClaim(input.organizationId(), input.claimId(),
                claim -> reimbursementService.markReviewed(claim.id(), input.note()));
    }

    @MutationMapping
    public FleetReimbursementClaimView approveReimbursementClaim(
            @Argument ApproveReimbursementClaimInput input
    ) {
        Long approved = input.approvedMinor() == null ? null : input.approvedMinor().longValue();
        return mutateOwnedClaim(input.organizationId(), input.claimId(),
                claim -> reimbursementService.approve(claim.id(), approved, input.note()));
    }

    @MutationMapping
    public FleetReimbursementClaimView rejectReimbursementClaim(
            @Argument ReviewReimbursementClaimInput input
    ) {
        return mutateOwnedClaim(input.organizationId(), input.claimId(),
                claim -> reimbursementService.reject(claim.id(), input.note()));
    }

    @MutationMapping
    public FleetReimbursementClaimView exportReimbursementClaim(
            @Argument ExportReimbursementClaimInput input
    ) {
        return mutateOwnedClaim(input.organizationId(), input.claimId(),
                claim -> reimbursementService.exportAccounting(claim.id()));
    }

    private FleetReimbursementClaimView mutateOwnedClaim(
            String organizationId,
            String claimId,
            java.util.function.Function<FleetReimbursementClaim, FleetReimbursementClaim> action
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        FleetReimbursementClaim owned = requireOwnedClaim(org, claimId);
        return FleetReimbursementClaimView.from(action.apply(owned));
    }

    private FleetReimbursementClaim requireOwnedClaim(String organizationId, String claimId) {
        FleetReimbursementClaim claim = reimbursementStore.findClaimById(claimId)
                .orElseThrow(() -> new FleetAccessDeniedException("Reimbursement claim not found"));
        if (!claim.organizationId().equals(organizationId)) {
            throw new FleetAccessDeniedException("Reimbursement claim not in active organization");
        }
        return claim;
    }

    private static ReimbursementChargingType parseChargingType(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("chargingType is required");
        }
        try {
            return ReimbursementChargingType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported reimbursement chargingType: " + raw);
        }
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
