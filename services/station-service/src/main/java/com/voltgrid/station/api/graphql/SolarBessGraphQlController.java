package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.load.SolarBessService;
import com.voltgrid.station.application.load.SolarBessStore;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.load.SiteSolarBessSnapshot;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.time.Instant;
import java.util.List;

/**
 * ENR-03 solar/BESS GraphQL surface.
 * Live inverter dispatch stays DISABLED; telemetry ingest + shadow planning only.
 */
@Controller
public class SolarBessGraphQlController {

    private final SolarBessService solarBessService;
    private final SolarBessStore solarBessStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public SolarBessGraphQlController(
            SolarBessService solarBessService,
            SolarBessStore solarBessStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.solarBessService = solarBessService;
        this.solarBessStore = solarBessStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public SolarBessStatusView solarBessStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return SolarBessStatusView.current();
    }

    @QueryMapping
    public SiteSolarBessSnapshotView siteSolarBessSnapshot(
            @Argument String organizationId,
            @Argument String snapshotId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return solarBessStore.findSnapshot(snapshotId)
                .filter(snapshot -> snapshot.organizationId().equals(org))
                .map(SiteSolarBessSnapshotView::from)
                .orElse(null);
    }

    @QueryMapping
    public SiteSolarBessSnapshotView latestSiteSolarBessSnapshot(
            @Argument String organizationId,
            @Argument String siteId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return solarBessStore.findLatestSnapshot(siteId)
                .filter(snapshot -> snapshot.organizationId().equals(org))
                .map(SiteSolarBessSnapshotView::from)
                .orElse(null);
    }

    @QueryMapping
    public List<SolarBessOptimizationPlanView> solarBessActivePlans(
            @Argument String organizationId,
            @Argument String siteId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return solarBessStore.listActivePlans(siteId).stream()
                .filter(plan -> plan.organizationId().equals(org))
                .map(SolarBessOptimizationPlanView::from)
                .toList();
    }

    @MutationMapping
    public SiteSolarBessSnapshotView ingestSolarBessTelemetry(@Argument IngestSolarBessTelemetryInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        boolean outage = Boolean.TRUE.equals(input.siteOutage());
        return SiteSolarBessSnapshotView.from(solarBessService.ingestTelemetry(
                org,
                input.siteId(),
                parseInstant(input.observedAt(), "observedAt"),
                input.meterImportWatts(),
                input.pvGenerationWatts(),
                input.batteryPowerWatts(),
                input.batterySocPercent(),
                input.batteryMinSocPercent(),
                input.batteryMaxSocPercent(),
                input.inverterMaxChargeWatts(),
                input.inverterMaxDischargeWatts(),
                input.gridImportCapWatts(),
                outage
        ));
    }

    @MutationMapping
    public SolarBessOptimizationPlanView planSolarBessOptimization(
            @Argument PlanSolarBessOptimizationInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        SiteSolarBessSnapshot snapshot = solarBessStore.findSnapshot(input.snapshotId())
                .filter(s -> s.organizationId().equals(org))
                .orElseThrow(() -> new IllegalArgumentException("Snapshot not found"));
        int desired = input.desiredBatteryPowerWatts() == null ? 0 : input.desiredBatteryPowerWatts();
        int demand = requireNonNegative(input.siteDemandWatts(), "siteDemandWatts");
        return SolarBessOptimizationPlanView.from(solarBessService.plan(snapshot.id(), desired, demand));
    }

    private static Instant parseInstant(String raw, String name) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return Instant.parse(raw.trim());
    }

    private static int requireNonNegative(Integer value, String name) {
        if (value == null || value < 0) {
            throw new IllegalArgumentException(name + " must be >= 0");
        }
        return value;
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
