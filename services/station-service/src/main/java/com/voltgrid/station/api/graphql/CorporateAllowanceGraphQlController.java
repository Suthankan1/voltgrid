package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.fleet.AllowanceStore;
import com.voltgrid.station.application.fleet.CorporateAllowanceService;
import com.voltgrid.station.application.fleet.FleetAccessDeniedException;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.fleet.AllowanceScopeType;
import com.voltgrid.station.domain.fleet.FleetAllowanceRule;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.time.Instant;
import java.util.List;

/**
 * FLT-02 corporate allowance GraphQL surface.
 * Provider settlement stays DISABLED; ledger ops are local only.
 */
@Controller
public class CorporateAllowanceGraphQlController {

    private final CorporateAllowanceService allowanceService;
    private final AllowanceStore allowanceStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public CorporateAllowanceGraphQlController(
            CorporateAllowanceService allowanceService,
            AllowanceStore allowanceStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.allowanceService = allowanceService;
        this.allowanceStore = allowanceStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public CorporateAllowanceStatusView corporateAllowanceStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return CorporateAllowanceStatusView.current();
    }

    @QueryMapping
    public List<FleetAllowanceRuleView> fleetAllowanceRules(
            @Argument String organizationId,
            @Argument String fleetId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return allowanceStore.listActiveRules(fleetId).stream()
                .filter(rule -> rule.organizationId().equals(org))
                .map(FleetAllowanceRuleView::from)
                .toList();
    }

    @QueryMapping
    public FleetAllowanceAvailableView fleetAllowanceAvailable(
            @Argument String organizationId,
            @Argument String ruleId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        requireOwnedRule(org, ruleId);
        return FleetAllowanceAvailableView.of(ruleId, allowanceService.availableMinor(ruleId));
    }

    @QueryMapping
    public List<FleetAllowanceLedgerEntryView> fleetAllowanceLedger(
            @Argument String organizationId,
            @Argument String ruleId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        requireOwnedRule(org, ruleId);
        return allowanceStore.listLedger(ruleId).stream()
                .map(FleetAllowanceLedgerEntryView::from)
                .toList();
    }

    @MutationMapping
    public FleetAllowanceRuleView createFleetAllowanceRule(@Argument CreateFleetAllowanceRuleInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        if (input.budgetMinor() == null || input.budgetMinor() < 0) {
            throw new IllegalArgumentException("budgetMinor must be >= 0");
        }
        AllowanceScopeType scopeType = parseScope(input.scopeType());
        return FleetAllowanceRuleView.from(allowanceService.createRule(
                org,
                input.fleetId(),
                input.budgetMinor().longValue(),
                Instant.parse(input.periodStart()),
                Instant.parse(input.periodEnd()),
                scopeType,
                input.scopeId()
        ));
    }

    @MutationMapping
    public FleetAllowanceLedgerEntryView reserveFleetAllowance(@Argument MutateFleetAllowanceInput input) {
        return mutate(input, AllowanceMutation.RESERVE);
    }

    @MutationMapping
    public FleetAllowanceLedgerEntryView consumeFleetAllowance(@Argument MutateFleetAllowanceInput input) {
        return mutate(input, AllowanceMutation.CONSUME);
    }

    @MutationMapping
    public FleetAllowanceLedgerEntryView releaseFleetAllowance(@Argument MutateFleetAllowanceInput input) {
        return mutate(input, AllowanceMutation.RELEASE);
    }

    private FleetAllowanceLedgerEntryView mutate(MutateFleetAllowanceInput input, AllowanceMutation mutation) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        String actorId = requireCurrentUserId(org);
        requireOwnedRule(org, input.ruleId());
        if (input.amountMinor() == null || input.amountMinor() <= 0) {
            throw new IllegalArgumentException("amountMinor must be > 0");
        }
        long amount = input.amountMinor().longValue();
        return FleetAllowanceLedgerEntryView.from(switch (mutation) {
            case RESERVE -> allowanceService.reserve(
                    input.ruleId(), amount, input.operationRef(), input.sessionRef(), actorId);
            case CONSUME -> allowanceService.consume(
                    input.ruleId(), amount, input.operationRef(), input.sessionRef(), actorId);
            case RELEASE -> allowanceService.release(
                    input.ruleId(), amount, input.operationRef(), input.sessionRef(), actorId);
        });
    }

    private FleetAllowanceRule requireOwnedRule(String organizationId, String ruleId) {
        FleetAllowanceRule rule = allowanceStore.findRule(ruleId)
                .orElseThrow(() -> new FleetAccessDeniedException("Allowance rule not found"));
        if (!rule.organizationId().equals(organizationId)) {
            throw new FleetAccessDeniedException("Allowance rule not in active organization");
        }
        return rule;
    }

    private static AllowanceScopeType parseScope(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("scopeType is required");
        }
        try {
            return AllowanceScopeType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported allowance scopeType: " + raw);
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

    private enum AllowanceMutation {
        RESERVE,
        CONSUME,
        RELEASE
    }
}
