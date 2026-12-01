package com.voltgrid.station.application.host;

import com.voltgrid.station.domain.host.HostFinanceViewMode;
import com.voltgrid.station.domain.host.HostPortalPilotMode;
import com.voltgrid.station.domain.host.HostSiteOperationalSnapshot.ObservationFreshness;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.security.Role;
import com.voltgrid.station.domain.security.RolePermissions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HostPortalQueryServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T06:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private SiteHostAssignmentService assignments;
    private HostPortalQueryService portal;

    @BeforeEach
    void setUp() {
        assignments = new SiteHostAssignmentService(new InMemorySiteHostAssignmentStore(), CLOCK);
        Map<String, HostPortalQueryService.SiteCatalogEntry> catalog = Map.of(
                "site-a1", new HostPortalQueryService.SiteCatalogEntry("site-a1", "org-a", "Host A Site 1"),
                "site-a2", new HostPortalQueryService.SiteCatalogEntry("site-a2", "org-a", "Host A Site 2"),
                "site-b1", new HostPortalQueryService.SiteCatalogEntry("site-b1", "org-b", "Host B Site 1")
        );
        Map<String, List<HostPortalQueryService.StationObservation>> observations = Map.of(
                "site-a1", List.of(
                        new HostPortalQueryService.StationObservation("st-a1", true, NOW.minusSeconds(60))
                ),
                "site-b1", List.of(
                        new HostPortalQueryService.StationObservation("st-b1", false, NOW.minusSeconds(3600))
                )
        );
        portal = new HostPortalQueryService(
                assignments,
                catalog::get,
                siteId -> observations.getOrDefault(siteId, List.of()),
                CLOCK
        );
    }

    @Test
    void siteHostRoleIsReadOnlyWithoutFinanceOrCommands() {
        assertThat(RolePermissions.hasPermission(Role.SITE_HOST, Permission.SITE_READ)).isTrue();
        assertThat(RolePermissions.hasPermission(Role.SITE_HOST, Permission.STATION_READ)).isTrue();
        assertThat(RolePermissions.hasPermission(Role.SITE_HOST, Permission.SESSION_READ)).isTrue();
        assertThat(RolePermissions.hasPermission(Role.SITE_HOST, Permission.LEDGER_READ)).isFalse();
        assertThat(RolePermissions.hasPermission(Role.SITE_HOST, Permission.LEDGER_WRITE)).isFalse();
        assertThat(RolePermissions.hasPermission(Role.SITE_HOST, Permission.REFUND_MANAGE)).isFalse();
        assertThat(RolePermissions.hasPermission(Role.SITE_HOST, Permission.STATION_COMMAND)).isFalse();
        assertThat(RolePermissions.hasPermission(Role.SITE_HOST, Permission.MEMBER_MANAGE)).isFalse();
    }

    @Test
    void twoHostsAcrossOrgsSeeOnlyAssignedSites() {
        assignments.assign("org-a", "site-a1", "host-1", "admin-a");
        assignments.assign("org-a", "site-a2", "host-1", "admin-a");
        assignments.assign("org-b", "site-b1", "host-2", "admin-b");

        assertThat(portal.listOwnedSites("org-a", "host-1"))
                .extracting(s -> s.siteId())
                .containsExactly("site-a1", "site-a2");
        assertThat(portal.listOwnedSites("org-b", "host-2"))
                .extracting(s -> s.siteId())
                .containsExactly("site-b1");
        assertThat(portal.listOwnedSites("org-a", "host-2")).isEmpty();
        assertThat(portal.listOwnedSites("org-b", "host-1")).isEmpty();

        assertThatThrownBy(() -> portal.getOwnedSite("org-a", "site-b1", "host-1"))
                .isInstanceOf(HostSiteAccessDeniedException.class);
        assertThatThrownBy(() -> portal.getOwnedSite("org-b", "site-a1", "host-2"))
                .isInstanceOf(HostSiteAccessDeniedException.class);
    }

    @Test
    void revocationRemovesAccessImmediately() {
        assignments.assign("org-a", "site-a1", "host-1", "admin-a");
        assertThat(portal.getOwnedSite("org-a", "site-a1", "host-1").siteName())
                .isEqualTo("Host A Site 1");

        assignments.revoke("org-a", "site-a1", "host-1");
        assertThatThrownBy(() -> portal.getOwnedSite("org-a", "site-a1", "host-1"))
                .isInstanceOf(HostSiteAccessDeniedException.class);
        assertThat(portal.listOwnedSites("org-a", "host-1")).isEmpty();
    }

    @Test
    void missingAndStaleObservationsDoNotInventUptime() {
        assignments.assign("org-a", "site-a2", "host-1", "admin-a");
        var missing = portal.getOwnedSite("org-a", "site-a2", "host-1");
        assertThat(missing.freshness()).isEqualTo(ObservationFreshness.MISSING);
        assertThat(missing.stationCount()).isZero();
        assertThat(missing.note()).contains("uptime not claimed");

        assignments.assign("org-b", "site-b1", "host-2", "admin-b");
        var stale = portal.getOwnedSite("org-b", "site-b1", "host-2");
        assertThat(stale.freshness()).isEqualTo(ObservationFreshness.STALE);
        assertThat(stale.note()).contains("uptime not claimed");
    }

    @Test
    void financeViewsStayDisabledEvenForAssignedHosts() {
        assertThat(portal.financeViewMode()).isEqualTo(HostFinanceViewMode.DISABLED);
        assertThat(portal.pilotMode()).isEqualTo(HostPortalPilotMode.READ_ONLY_OPERATIONS);

        assignments.assign("org-a", "site-a1", "host-1", "admin-a");
        assertThatThrownBy(() -> portal.getFinanceView("org-a", "site-a1", "host-1"))
                .isInstanceOf(HostFinanceDisabledException.class)
                .extracting(ex -> ((HostFinanceDisabledException) ex).mode())
                .isEqualTo(HostFinanceViewMode.DISABLED);

        assertThatThrownBy(() -> portal.getFinanceView("org-a", "site-a1", "intruder"))
                .isInstanceOf(HostSiteAccessDeniedException.class);
    }
}
