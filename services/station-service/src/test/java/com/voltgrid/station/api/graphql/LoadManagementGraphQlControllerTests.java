package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.load.LoadManagementService;
import com.voltgrid.station.application.load.LoadManagementStore;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.load.SiteImportLimit;
import com.voltgrid.station.domain.load.StaticLoadAllocation;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(LoadManagementGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class LoadManagementGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private LoadManagementService loadManagementService;

    @MockitoBean
    private LoadManagementStore loadManagementStore;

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
    void shouldReportDynamicControlDisabled() {
        graphQlTester.document("""
                query {
                  loadManagementStatus(organizationId: "org-a") {
                    dynamicControlMode
                    dynamicRemoteDispatchAllowed
                    staticAllocationAllowed
                  }
                }
                """)
                .execute()
                .path("loadManagementStatus.dynamicControlMode").entity(String.class).isEqualTo("DISABLED")
                .path("loadManagementStatus.dynamicRemoteDispatchAllowed").entity(Boolean.class).isEqualTo(false)
                .path("loadManagementStatus.staticAllocationAllowed").entity(Boolean.class).isEqualTo(true);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldPublishImportLimitWithoutDynamicDispatch() {
        when(loadManagementService.publishImportLimit(
                eq("org-a"), eq("site-1"), eq(100), eq(3),
                eq("UTILITY"), eq("ops-1"), eq(Instant.parse("2026-12-01T00:00:00Z"))
        )).thenReturn(sampleLimit());

        graphQlTester.document("""
                mutation {
                  publishSiteImportLimit(input: {
                    organizationId: "org-a"
                    siteId: "site-1"
                    limitAmps: 100
                    phaseCount: 3
                    source: "UTILITY"
                    approvedBy: "ops-1"
                    effectiveFrom: "2026-12-01T00:00:00Z"
                  }) {
                    id
                    limitAmps
                    status
                  }
                }
                """)
                .execute()
                .path("publishSiteImportLimit.id").entity(String.class).isEqualTo("sil_1")
                .path("publishSiteImportLimit.limitAmps").entity(Integer.class).isEqualTo(100);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    @Test
    void shouldListOrgScopedAllocations() {
        when(loadManagementStore.findActiveLimit("site-1")).thenReturn(Optional.of(sampleLimit()));
        when(loadManagementStore.listAllocations("site-1", "sil_1"))
                .thenReturn(List.of(sampleAllocation()));

        graphQlTester.document("""
                query {
                  siteStaticLoadAllocations(organizationId: "org-a", siteId: "site-1") {
                    id
                    allocatedAmps
                    stationId
                  }
                }
                """)
                .execute()
                .path("siteStaticLoadAllocations[0].id").entity(String.class).isEqualTo("sla_1")
                .path("siteStaticLoadAllocations[0].allocatedAmps").entity(Integer.class).isEqualTo(32);
    }

    private static SiteImportLimit sampleLimit() {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        return new SiteImportLimit(
                "sil_1", "org-a", "site-1", 1, 100, 3,
                "UTILITY", "ops-1", Instant.parse("2026-12-01T00:00:00Z"), null,
                "ACTIVE", now
        );
    }

    private static StaticLoadAllocation sampleAllocation() {
        return new StaticLoadAllocation(
                "sla_1", "org-a", "site-1", "sil_1", "stn-1", 1, 32,
                Instant.parse("2026-12-01T10:00:00Z")
        );
    }
}
