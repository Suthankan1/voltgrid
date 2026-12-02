package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.roaming.RoamingSettlementService;
import com.voltgrid.station.application.roaming.RoamingStore;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.roaming.RoamingCdrReconcileRecord;
import com.voltgrid.station.domain.roaming.RoamingReconcileStatus;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(RoamingSettlementGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class RoamingSettlementGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private RoamingSettlementService roamingSettlementService;

    @MockitoBean
    private RoamingStore roamingStore;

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
    void shouldReportLiveSettlementDisabled() {
        graphQlTester.document("""
                query {
                  roamingSettlementStatus(organizationId: "org-a") {
                    settlementMode
                    exportMode
                    liveSettlementAllowed
                    partnerExportOrPayoutAllowed
                    sandboxReconcileAllowed
                  }
                }
                """)
                .execute()
                .path("roamingSettlementStatus.settlementMode").entity(String.class).isEqualTo("DISABLED")
                .path("roamingSettlementStatus.exportMode").entity(String.class).isEqualTo("DISABLED")
                .path("roamingSettlementStatus.liveSettlementAllowed").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldReconcileSandboxWithoutLiveSettlement() {
        when(roamingSettlementService.reconcileSandboxCdr(
                eq("org-a"), eq("NL*ABC"), eq("cdr-1"), eq("tv-1"),
                eq(new BigDecimal("100.00")), eq(new BigDecimal("100.00"))
        )).thenReturn(sampleRecord());

        graphQlTester.document("""
                mutation {
                  reconcileSandboxRoamingCdr(input: {
                    organizationId: "org-a"
                    partnerPartyId: "NL*ABC"
                    cdrId: "cdr-1"
                    tariffVersionId: "tv-1"
                    expectedAmountLkr: "100.00"
                    partnerAmountLkr: "100.00"
                  }) {
                    id
                    status
                    liveSettlementAuthorized
                  }
                }
                """)
                .execute()
                .path("reconcileSandboxRoamingCdr.id").entity(String.class).isEqualTo("rcr_1")
                .path("reconcileSandboxRoamingCdr.liveSettlementAuthorized").entity(Boolean.class).isEqualTo(false)
                .path("reconcileSandboxRoamingCdr.status").entity(String.class).isEqualTo("MATCHED_SANDBOX");

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    private static RoamingCdrReconcileRecord sampleRecord() {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        return new RoamingCdrReconcileRecord(
                "rcr_1", "org-a", "NL*ABC", "cdr-1", "tv-1",
                new BigDecimal("100.00"), new BigDecimal("100.00"),
                RoamingReconcileStatus.MATCHED_SANDBOX, false,
                "Sandbox CDR matched tariff snapshot; live settlement DISABLED",
                1, now, now
        );
    }
}
