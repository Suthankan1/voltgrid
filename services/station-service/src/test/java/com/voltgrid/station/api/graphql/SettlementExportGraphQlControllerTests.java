package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.settlement.RoamingExportDisabledException;
import com.voltgrid.station.application.settlement.SettlementExportService;
import com.voltgrid.station.application.settlement.SettlementStore;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.settlement.RoamingExportMode;
import com.voltgrid.station.domain.settlement.SettlementExportJob;
import com.voltgrid.station.domain.settlement.SettlementPeriodSnapshot;
import com.voltgrid.station.domain.settlement.SettlementScopeType;
import com.voltgrid.station.domain.settlement.SettlementSnapshotStatus;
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
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(SettlementExportGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class SettlementExportGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private SettlementExportService settlementExportService;

    @MockitoBean
    private SettlementStore settlementStore;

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
    void shouldReportRoamingExportDisabled() {
        graphQlTester.document("""
                query {
                  settlementExportStatus(organizationId: "org-a") {
                    roamingExportMode
                    roamingExportEnabled
                    maxExportRows
                  }
                }
                """)
                .execute()
                .path("settlementExportStatus.roamingExportMode").entity(String.class).isEqualTo("DISABLED")
                .path("settlementExportStatus.roamingExportEnabled").entity(Boolean.class).isEqualTo(false)
                .path("settlementExportStatus.maxExportRows").entity(Integer.class).isEqualTo(5000);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldCreateCloseAndExportCsv() {
        SettlementPeriodSnapshot open = sampleSnapshot(SettlementSnapshotStatus.OPEN, null);
        SettlementPeriodSnapshot closed = sampleSnapshot(
                SettlementSnapshotStatus.CLOSED, Instant.parse("2026-12-01T12:00:00Z"));
        SettlementExportJob job = new SettlementExportJob(
                "sej_1", "org-a", "sps_1", "CSV", "READY", 2, "abc",
                "snapshotId,netMinor\nsps_1,8000\n", "ops-1",
                Instant.parse("2026-12-01T12:01:00Z")
        );

        when(settlementExportService.createSnapshot(
                eq("org-a"), eq(SettlementScopeType.CPO), eq(null), any(), any(), any()
        )).thenReturn(open);
        when(settlementExportService.closeSnapshot("org-a", "sps_1")).thenReturn(closed);
        when(settlementExportService.exportCsv("org-a", "sps_1", "ops-1")).thenReturn(job);

        graphQlTester.document("""
                mutation {
                  createSettlementPeriodSnapshot(input: {
                    organizationId: "org-a"
                    scopeType: CPO
                    periodStart: "2026-12-01T00:00:00Z"
                    periodEnd: "2026-12-02T00:00:00Z"
                    sourceLines: [
                      { referenceId: "tx-1", grossMinor: 10000, refundMinor: 1000, feeMinor: 1000 }
                    ]
                  }) {
                    id
                    netMinor
                    missingSourceCount
                    status
                  }
                }
                """)
                .execute()
                .path("createSettlementPeriodSnapshot.id").entity(String.class).isEqualTo("sps_1")
                .path("createSettlementPeriodSnapshot.netMinor").entity(Integer.class).isEqualTo(8000)
                .path("createSettlementPeriodSnapshot.status").entity(String.class).isEqualTo("OPEN");

        graphQlTester.document("""
                mutation {
                  closeSettlementPeriodSnapshot(input: {
                    organizationId: "org-a"
                    snapshotId: "sps_1"
                  }) {
                    status
                    closedAt
                  }
                }
                """)
                .execute()
                .path("closeSettlementPeriodSnapshot.status").entity(String.class).isEqualTo("CLOSED");

        graphQlTester.document("""
                mutation {
                  exportSettlementCsv(input: {
                    organizationId: "org-a"
                    snapshotId: "sps_1"
                  }) {
                    id
                    format
                    status
                    rowCount
                  }
                }
                """)
                .execute()
                .path("exportSettlementCsv.id").entity(String.class).isEqualTo("sej_1")
                .path("exportSettlementCsv.format").entity(String.class).isEqualTo("CSV")
                .path("exportSettlementCsv.rowCount").entity(Integer.class).isEqualTo(2);

        verify(tenantAuthorizationService, atLeastOnce()).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    @Test
    void shouldRejectRoamingPartnerWhileDisabled() {
        when(settlementExportService.createSnapshot(
                eq("org-a"), eq(SettlementScopeType.ROAMING_PARTNER), any(), any(), any(), any()
        )).thenThrow(new RoamingExportDisabledException(RoamingExportMode.DISABLED));

        graphQlTester.document("""
                mutation {
                  createSettlementPeriodSnapshot(input: {
                    organizationId: "org-a"
                    scopeType: ROAMING_PARTNER
                    periodStart: "2026-12-01T00:00:00Z"
                    periodEnd: "2026-12-02T00:00:00Z"
                    sourceLines: []
                  }) {
                    id
                  }
                }
                """)
                .execute()
                .errors()
                .satisfy(errors -> {
                    if (errors.isEmpty()) {
                        throw new AssertionError("expected roaming export disabled error");
                    }
                    var extensions = errors.getFirst().getExtensions();
                    if (extensions == null || !"ROAMING_EXPORT_DISABLED".equals(extensions.get("code"))) {
                        throw new AssertionError("expected ROAMING_EXPORT_DISABLED, got " + extensions);
                    }
                });
    }

    private static SettlementPeriodSnapshot sampleSnapshot(
            SettlementSnapshotStatus status,
            Instant closedAt
    ) {
        return new SettlementPeriodSnapshot(
                "sps_1", "org-a", SettlementScopeType.CPO, null,
                Instant.parse("2026-12-01T00:00:00Z"),
                Instant.parse("2026-12-02T00:00:00Z"),
                "LKR", 10_000L, 1_000L, 1_000L, 8_000L, 1, 0, status,
                Instant.parse("2026-12-01T10:00:00Z"),
                closedAt
        );
    }
}
