package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.host.HostFinanceDisabledException;
import com.voltgrid.station.application.host.HostPortalQueryService;
import com.voltgrid.station.application.host.HostSiteAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.host.HostFinanceViewMode;
import com.voltgrid.station.domain.host.HostSiteOperationalSnapshot;
import com.voltgrid.station.domain.host.HostSiteOperationalSnapshot.ObservationFreshness;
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
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(HostPortalGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class HostPortalGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private HostPortalQueryService hostPortalQueryService;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-a");
        SecurityContext.set(new AuthenticatedUser("host-1", "host@voltgrid.lk", Set.of("SITE_HOST"), "org-a"));
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportFinanceAndUptimeGatesDisabled() {
        graphQlTester.document("""
                query {
                  hostPortalStatus(organizationId: "org-a") {
                    pilotMode
                    financeViewMode
                    uptimeClaimAllowed
                    financeViewsEnabled
                  }
                }
                """)
                .execute()
                .path("hostPortalStatus.pilotMode").entity(String.class).isEqualTo("READ_ONLY_OPERATIONS")
                .path("hostPortalStatus.financeViewMode").entity(String.class).isEqualTo("DISABLED")
                .path("hostPortalStatus.uptimeClaimAllowed").entity(Boolean.class).isEqualTo(false)
                .path("hostPortalStatus.financeViewsEnabled").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.SITE_READ);
    }

    @Test
    void shouldListAssignedSitesWithoutUptimeClaim() {
        when(hostPortalQueryService.listOwnedSites("org-a", "host-1")).thenReturn(List.of(
                new HostSiteOperationalSnapshot(
                        "org-a",
                        "site-a1",
                        "Host A Site 1",
                        1,
                        1,
                        ObservationFreshness.FRESH,
                        Instant.parse("2026-12-01T12:00:00Z"),
                        "Operational read-only pilot"
                )
        ));

        graphQlTester.document("""
                query {
                  hostOwnedSites(organizationId: "org-a") {
                    siteId
                    siteName
                    stationCount
                    onlineStationCount
                    freshness
                    uptimeClaimAllowed
                    note
                  }
                }
                """)
                .execute()
                .path("hostOwnedSites[0].siteId").entity(String.class).isEqualTo("site-a1")
                .path("hostOwnedSites[0].freshness").entity(String.class).isEqualTo("FRESH")
                .path("hostOwnedSites[0].uptimeClaimAllowed").entity(Boolean.class).isEqualTo(false);

        verify(hostPortalQueryService).listOwnedSites("org-a", "host-1");
    }

    @Test
    void shouldDenyUnassignedSite() {
        when(hostPortalQueryService.getOwnedSite("org-a", "site-x", "host-1"))
                .thenThrow(new HostSiteAccessDeniedException("Site not assigned to host", "org-a", "site-x", "host-1"));

        graphQlTester.document("""
                query {
                  hostOwnedSite(organizationId: "org-a", siteId: "site-x") {
                    siteId
                  }
                }
                """)
                .execute()
                .errors()
                .satisfy(errors -> {
                    org.assertj.core.api.Assertions.assertThat(errors).hasSize(1);
                    org.assertj.core.api.Assertions.assertThat(errors.get(0).getMessage())
                            .contains("Site not assigned to host");
                    org.assertj.core.api.Assertions.assertThat(errors.get(0).getExtensions())
                            .containsEntry("code", "HOST_SITE_ACCESS_DENIED");
                });
    }

    @Test
    void shouldFailClosedOnFinanceView() {
        doThrow(new HostFinanceDisabledException(HostFinanceViewMode.DISABLED))
                .when(hostPortalQueryService).getFinanceView(eq("org-a"), eq("site-a1"), eq("host-1"));

        graphQlTester.document("""
                query {
                  hostFinanceView(organizationId: "org-a", siteId: "site-a1") {
                    mode
                    enabled
                  }
                }
                """)
                .execute()
                .errors()
                .satisfy(errors -> {
                    org.assertj.core.api.Assertions.assertThat(errors).hasSize(1);
                    org.assertj.core.api.Assertions.assertThat(errors.get(0).getExtensions())
                            .containsEntry("code", "HOST_FINANCE_DISABLED")
                            .containsEntry("financeViewMode", "DISABLED");
                });
    }
}
