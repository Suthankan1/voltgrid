package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.fleet.AllowanceStore;
import com.voltgrid.station.application.fleet.CorporateAllowanceService;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.fleet.AllowanceLedgerOperation;
import com.voltgrid.station.domain.fleet.AllowanceRuleStatus;
import com.voltgrid.station.domain.fleet.AllowanceScopeType;
import com.voltgrid.station.domain.fleet.FleetAllowanceLedgerEntry;
import com.voltgrid.station.domain.fleet.FleetAllowanceRule;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(CorporateAllowanceGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class CorporateAllowanceGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private CorporateAllowanceService allowanceService;

    @MockitoBean
    private AllowanceStore allowanceStore;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-a");
        SecurityContext.set(new AuthenticatedUser("ops-1", "ops@voltgrid.lk", Set.of("ORG_ADMIN"), "org-a"));
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportSettlementDisabled() {
        graphQlTester.document("""
                query {
                  corporateAllowanceStatus(organizationId: "org-a") {
                    settlementMode
                    settlementEnabled
                  }
                }
                """)
                .execute()
                .path("corporateAllowanceStatus.settlementMode").entity(String.class).isEqualTo("DISABLED")
                .path("corporateAllowanceStatus.settlementEnabled").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldCreateRuleAndReserveWithoutSettlement() {
        FleetAllowanceRule rule = sampleRule();
        when(allowanceService.createRule(
                eq("org-a"), eq("flt-1"), eq(10_000L), any(), any(), eq(AllowanceScopeType.FLEET), eq(null)
        )).thenReturn(rule);
        when(allowanceStore.findRule("far_1")).thenReturn(Optional.of(rule));
        when(allowanceService.reserve(eq("far_1"), eq(1000L), eq("op-1"), eq(null), eq("ops-1")))
                .thenReturn(new FleetAllowanceLedgerEntry(
                        "fal_1", "org-a", "flt-1", "far_1",
                        AllowanceLedgerOperation.RESERVE, 1000L, "op-1", null, "ops-1",
                        Instant.parse("2026-12-01T10:00:00Z")
                ));

        graphQlTester.document("""
                mutation {
                  createFleetAllowanceRule(input: {
                    organizationId: "org-a"
                    fleetId: "flt-1"
                    budgetMinor: 10000
                    periodStart: "2026-12-01T00:00:00Z"
                    periodEnd: "2026-12-31T00:00:00Z"
                    scopeType: FLEET
                  }) {
                    id
                    budgetMinor
                    status
                  }
                }
                """)
                .execute()
                .path("createFleetAllowanceRule.id").entity(String.class).isEqualTo("far_1")
                .path("createFleetAllowanceRule.budgetMinor").entity(Integer.class).isEqualTo(10000);

        graphQlTester.document("""
                mutation {
                  reserveFleetAllowance(input: {
                    organizationId: "org-a"
                    ruleId: "far_1"
                    amountMinor: 1000
                    operationRef: "op-1"
                  }) {
                    id
                    operation
                    amountMinor
                  }
                }
                """)
                .execute()
                .path("reserveFleetAllowance.operation").entity(String.class).isEqualTo("RESERVE")
                .path("reserveFleetAllowance.amountMinor").entity(Integer.class).isEqualTo(1000);

        verify(tenantAuthorizationService, atLeastOnce()).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    @Test
    void shouldListActiveRulesForFleet() {
        when(allowanceStore.listActiveRules("flt-1")).thenReturn(List.of(sampleRule()));

        graphQlTester.document("""
                query {
                  fleetAllowanceRules(organizationId: "org-a", fleetId: "flt-1") {
                    id
                    fleetId
                    status
                  }
                }
                """)
                .execute()
                .path("fleetAllowanceRules[0].id").entity(String.class).isEqualTo("far_1")
                .path("fleetAllowanceRules[0].status").entity(String.class).isEqualTo("ACTIVE");
    }

    private static FleetAllowanceRule sampleRule() {
        return new FleetAllowanceRule(
                "far_1", "org-a", "flt-1", 1, "LKR", "Asia/Colombo",
                Instant.parse("2026-12-01T00:00:00Z"),
                Instant.parse("2026-12-31T00:00:00Z"),
                10_000L,
                AllowanceScopeType.FLEET,
                null,
                AllowanceRuleStatus.ACTIVE,
                Instant.parse("2026-12-01T00:00:00Z")
        );
    }
}
