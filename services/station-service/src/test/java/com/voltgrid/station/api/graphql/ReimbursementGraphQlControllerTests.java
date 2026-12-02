package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.fleet.ReimbursementService;
import com.voltgrid.station.application.fleet.ReimbursementStore;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.fleet.FleetReimbursementClaim;
import com.voltgrid.station.domain.fleet.FleetReimbursementPolicy;
import com.voltgrid.station.domain.fleet.ReimbursementChargingType;
import com.voltgrid.station.domain.fleet.ReimbursementClaimStatus;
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

@GraphQlTest(ReimbursementGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class ReimbursementGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private ReimbursementService reimbursementService;

    @MockitoBean
    private ReimbursementStore reimbursementStore;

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
    void shouldReportPayoutDisabled() {
        graphQlTester.document("""
                query {
                  reimbursementStatus(organizationId: "org-a") {
                    payoutMode
                    payoutEnabled
                    accountingExportAllowed
                  }
                }
                """)
                .execute()
                .path("reimbursementStatus.payoutMode").entity(String.class).isEqualTo("DISABLED")
                .path("reimbursementStatus.payoutEnabled").entity(Boolean.class).isEqualTo(false)
                .path("reimbursementStatus.accountingExportAllowed").entity(Boolean.class).isEqualTo(true);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldPublishPolicyAndExportWithoutPayout() {
        FleetReimbursementPolicy policy = samplePolicy();
        FleetReimbursementClaim submitted = sampleClaim(ReimbursementClaimStatus.SUBMITTED, null);
        FleetReimbursementClaim approved = sampleClaim(ReimbursementClaimStatus.APPROVED, 4500L);
        FleetReimbursementClaim exported = sampleClaim(ReimbursementClaimStatus.EXPORTED, 4500L);

        when(reimbursementService.publishPolicy(
                eq("org-a"), eq("flt-1"), eq(ReimbursementChargingType.HOME),
                eq("LKR"), eq(90L), any()
        )).thenReturn(policy);
        when(reimbursementService.submitClaim(
                eq("org-a"), eq("flt-1"), eq("drv-1"), eq("veh-1"),
                eq(ReimbursementChargingType.HOME), eq("ev-1"), eq("sess-1"), eq(50_000L)
        )).thenReturn(submitted);
        when(reimbursementStore.findClaimById("rclaim_1")).thenReturn(Optional.of(submitted), Optional.of(approved));
        when(reimbursementService.approve(eq("rclaim_1"), eq(null), eq("ok"))).thenReturn(approved);
        when(reimbursementService.exportAccounting("rclaim_1")).thenReturn(exported);

        graphQlTester.document("""
                mutation {
                  publishReimbursementPolicy(input: {
                    organizationId: "org-a"
                    fleetId: "flt-1"
                    chargingType: HOME
                    currency: "LKR"
                    rateMinorPerKwh: 90
                    effectiveFrom: "2026-12-01T00:00:00Z"
                  }) {
                    id
                    rateMinorPerKwh
                    status
                  }
                }
                """)
                .execute()
                .path("publishReimbursementPolicy.id").entity(String.class).isEqualTo("rpol_1")
                .path("publishReimbursementPolicy.rateMinorPerKwh").entity(Integer.class).isEqualTo(90);

        graphQlTester.document("""
                mutation {
                  submitReimbursementClaim(input: {
                    organizationId: "org-a"
                    fleetId: "flt-1"
                    driverSubjectId: "drv-1"
                    vehicleId: "veh-1"
                    chargingType: HOME
                    evidenceRef: "ev-1"
                    sessionRef: "sess-1"
                    energyWh: 50000
                  }) {
                    id
                    claimedMinor
                    payoutApplied
                    status
                  }
                }
                """)
                .execute()
                .path("submitReimbursementClaim.id").entity(String.class).isEqualTo("rclaim_1")
                .path("submitReimbursementClaim.claimedMinor").entity(Integer.class).isEqualTo(4500)
                .path("submitReimbursementClaim.payoutApplied").entity(Boolean.class).isEqualTo(false);

        graphQlTester.document("""
                mutation {
                  approveReimbursementClaim(input: {
                    organizationId: "org-a"
                    claimId: "rclaim_1"
                    note: "ok"
                  }) {
                    status
                    approvedMinor
                    payoutApplied
                  }
                }
                """)
                .execute()
                .path("approveReimbursementClaim.status").entity(String.class).isEqualTo("APPROVED")
                .path("approveReimbursementClaim.approvedMinor").entity(Integer.class).isEqualTo(4500)
                .path("approveReimbursementClaim.payoutApplied").entity(Boolean.class).isEqualTo(false);

        graphQlTester.document("""
                mutation {
                  exportReimbursementClaim(input: {
                    organizationId: "org-a"
                    claimId: "rclaim_1"
                  }) {
                    status
                    payoutApplied
                  }
                }
                """)
                .execute()
                .path("exportReimbursementClaim.status").entity(String.class).isEqualTo("EXPORTED")
                .path("exportReimbursementClaim.payoutApplied").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService, atLeastOnce()).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    @Test
    void shouldListOrgScopedClaims() {
        when(reimbursementStore.listClaimsByFleet("flt-1")).thenReturn(List.of(
                sampleClaim(ReimbursementClaimStatus.SUBMITTED, null),
                new FleetReimbursementClaim(
                        "rclaim_other", "org-b", "flt-1", "rpol_x", "drv-x", null,
                        ReimbursementChargingType.PUBLIC, "ev-x", null, 1000L, 100L, null, "LKR",
                        ReimbursementClaimStatus.SUBMITTED, null, "snap",
                        Instant.parse("2026-12-01T10:00:00Z"),
                        Instant.parse("2026-12-01T10:00:00Z")
                )
        ));

        graphQlTester.document("""
                query {
                  fleetReimbursementClaims(organizationId: "org-a", fleetId: "flt-1") {
                    id
                    organizationId
                  }
                }
                """)
                .execute()
                .path("fleetReimbursementClaims").entityList(Object.class).hasSize(1)
                .path("fleetReimbursementClaims[0].id").entity(String.class).isEqualTo("rclaim_1");
    }

    private static FleetReimbursementPolicy samplePolicy() {
        return new FleetReimbursementPolicy(
                "rpol_1", "org-a", "flt-1", 1, ReimbursementChargingType.HOME, "LKR", 90L,
                "ACTIVE",
                Instant.parse("2026-12-01T00:00:00Z"),
                null,
                Instant.parse("2026-12-01T00:00:00Z")
        );
    }

    private static FleetReimbursementClaim sampleClaim(ReimbursementClaimStatus status, Long approvedMinor) {
        return new FleetReimbursementClaim(
                "rclaim_1", "org-a", "flt-1", "rpol_1", "drv-1", "veh-1",
                ReimbursementChargingType.HOME, "ev-1", "sess-1", 50_000L, 4500L, approvedMinor, "LKR",
                status, status == ReimbursementClaimStatus.EXPORTED ? "exported" : null,
                "policy=rpol_1;version=1;type=HOME;rateMinorPerKwh=90;currency=LKR",
                Instant.parse("2026-12-01T10:00:00Z"),
                Instant.parse("2026-12-01T10:05:00Z")
        );
    }
}
