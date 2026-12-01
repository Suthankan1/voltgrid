package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.SiteSolarBessSnapshot;
import com.voltgrid.station.domain.load.SolarBessDispatchMode;
import com.voltgrid.station.domain.load.SolarBessOptimizationPlan;
import com.voltgrid.station.domain.load.SolarBessPlanStatus;
import com.voltgrid.station.domain.load.TelemetryFreshness;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * ENR-03 solar / BESS foundation.
 * {@link SolarBessDispatchMode#DISABLED} — shadow planning and safe fallback only; no live inverter dispatch.
 */
@Service
public class SolarBessService {

    public static final SolarBessDispatchMode DISPATCH_MODE = SolarBessDispatchMode.DISABLED;
    public static final Duration TELEMETRY_STALE_AFTER = Duration.ofMinutes(5);

    private final SolarBessStore store;
    private final Clock clock;

    public SolarBessService(SolarBessStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public SolarBessDispatchMode dispatchMode() {
        return DISPATCH_MODE;
    }

    public SiteSolarBessSnapshot ingestTelemetry(
            String organizationId,
            String siteId,
            Instant observedAt,
            Long meterImportWatts,
            Long pvGenerationWatts,
            Long batteryPowerWatts,
            Integer batterySocPercent,
            Integer batteryMinSocPercent,
            Integer batteryMaxSocPercent,
            Integer inverterMaxChargeWatts,
            Integer inverterMaxDischargeWatts,
            Integer gridImportCapWatts,
            boolean siteOutage
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(siteId, "siteId");
        Objects.requireNonNull(observedAt, "observedAt");

        Instant now = clock.instant();
        TelemetryFreshness meter = freshness(meterImportWatts, observedAt, now);
        TelemetryFreshness pv = freshness(pvGenerationWatts, observedAt, now);
        TelemetryFreshness battery = freshness(batteryPowerWatts, observedAt, now);
        if (batterySocPercent == null) {
            battery = TelemetryFreshness.MISSING;
        }

        boolean incomplete = meter != TelemetryFreshness.FRESH
                || pv != TelemetryFreshness.FRESH
                || battery != TelemetryFreshness.FRESH;
        boolean safeFallback = incomplete || siteOutage;

        String note;
        if (siteOutage) {
            note = "Site outage — safe fallback: no BESS discharge; grid import capped; live dispatch blocked";
        } else if (incomplete) {
            note = "Missing or stale meter/PV/BESS telemetry — safe fallback active; live dispatch blocked";
        } else {
            note = "Verified meter/PV/BESS state; shadow planning allowed; live dispatch still DISABLED";
        }

        return store.saveSnapshot(new SiteSolarBessSnapshot(
                newSnapshotId(),
                organizationId.trim(),
                siteId.trim(),
                observedAt,
                meterImportWatts,
                pvGenerationWatts,
                batteryPowerWatts,
                batterySocPercent,
                batteryMinSocPercent != null ? batteryMinSocPercent : 10,
                batteryMaxSocPercent != null ? batteryMaxSocPercent : 90,
                inverterMaxChargeWatts,
                inverterMaxDischargeWatts,
                gridImportCapWatts,
                meter,
                pv,
                battery,
                safeFallback,
                note,
                now
        ));
    }

    public SolarBessOptimizationPlan plan(
            String snapshotId,
            int desiredBatteryPowerWatts,
            int siteDemandWatts
    ) {
        SiteSolarBessSnapshot snapshot = store.findSnapshot(snapshotId)
                .orElseThrow(() -> new IllegalArgumentException("Snapshot not found"));
        if (siteDemandWatts < 0) {
            throw new IllegalArgumentException("siteDemandWatts must be >= 0");
        }

        Instant now = clock.instant();
        if (snapshot.safeFallbackActive()) {
            return store.savePlan(new SolarBessOptimizationPlan(
                    newPlanId(),
                    snapshot.organizationId(),
                    snapshot.siteId(),
                    snapshot.id(),
                    SolarBessPlanStatus.SAFE_FALLBACK,
                    0,
                    cappedImport(siteDemandWatts, snapshot.gridImportCapWatts()),
                    true,
                    true,
                    true,
                    false,
                    "Safe fallback: hold BESS idle and respect grid import cap until telemetry recovers",
                    1,
                    now,
                    now
            ));
        }

        int maxCharge = snapshot.inverterMaxChargeWatts() != null ? snapshot.inverterMaxChargeWatts() : 0;
        int maxDischarge = snapshot.inverterMaxDischargeWatts() != null ? snapshot.inverterMaxDischargeWatts() : 0;
        int minSoc = snapshot.batteryMinSocPercent() != null ? snapshot.batteryMinSocPercent() : 10;
        int maxSoc = snapshot.batteryMaxSocPercent() != null ? snapshot.batteryMaxSocPercent() : 90;
        int soc = snapshot.batterySocPercent() != null ? snapshot.batterySocPercent() : minSoc;

        int target = desiredBatteryPowerWatts;
        boolean inverterOk = true;
        boolean boundsOk = true;
        String reject = null;

        if (target > maxCharge) {
            inverterOk = false;
            reject = "Inverter rejected charge setpoint above max charge watts";
            target = maxCharge;
        } else if (target < -maxDischarge) {
            inverterOk = false;
            reject = "Inverter rejected discharge setpoint above max discharge watts";
            target = -maxDischarge;
        }

        if (target > 0 && soc >= maxSoc) {
            boundsOk = false;
            reject = "Battery at or above max SoC — charge blocked";
            target = 0;
        } else if (target < 0 && soc <= minSoc) {
            boundsOk = false;
            reject = "Battery at or below min SoC — discharge blocked";
            target = 0;
        }

        long pv = snapshot.pvGenerationWatts() != null ? snapshot.pvGenerationWatts() : 0L;
        // Positive battery power charges from site; negative discharges to site.
        long netGrid = siteDemandWatts - pv + target;
        if (netGrid < 0) {
            netGrid = 0;
        }
        int expectedImport = (int) Math.min(Integer.MAX_VALUE, netGrid);
        boolean gridOk = snapshot.gridImportCapWatts() == null
                || expectedImport <= snapshot.gridImportCapWatts();
        if (!gridOk) {
            // Prefer discharge / reduced charge to stay under import cap.
            int over = expectedImport - snapshot.gridImportCapWatts();
            target = target - over;
            if (target < -maxDischarge) {
                target = -maxDischarge;
            }
            if (target < 0 && soc <= minSoc) {
                target = 0;
                boundsOk = false;
                reject = "Cannot meet grid import cap without violating battery min SoC";
            }
            netGrid = siteDemandWatts - pv + target;
            if (netGrid < 0) {
                netGrid = 0;
            }
            expectedImport = (int) Math.min(Integer.MAX_VALUE, netGrid);
            gridOk = expectedImport <= snapshot.gridImportCapWatts();
            if (!gridOk && reject == null) {
                reject = "Grid import cap exceeded even after BESS adjustment";
            }
        }

        List<SolarBessOptimizationPlan> active = store.listActivePlans(snapshot.siteId());
        if (!active.isEmpty()) {
            for (SolarBessOptimizationPlan prior : active) {
                store.savePlan(new SolarBessOptimizationPlan(
                        prior.id(), prior.organizationId(), prior.siteId(), prior.snapshotId(),
                        SolarBessPlanStatus.SUPERSEDED, prior.targetBatteryPowerWatts(),
                        prior.expectedGridImportWatts(), prior.respectsBatteryBounds(),
                        prior.respectsInverterLimits(), prior.respectsGridImportCap(),
                        false, prior.rationale() + " [superseded by conflicting schedule]",
                        prior.version(), prior.createdAt(), now
                ));
            }
        }

        SolarBessPlanStatus status;
        String rationale;
        if (!inverterOk || !boundsOk || !gridOk) {
            status = SolarBessPlanStatus.REJECTED;
            rationale = reject != null ? reject : "Plan rejected by safety constraints";
            target = 0;
            expectedImport = cappedImport(siteDemandWatts - (int) Math.min(siteDemandWatts, pv), snapshot.gridImportCapWatts());
        } else {
            status = SolarBessPlanStatus.OPTIMIZED_SHADOW;
            rationale = "Shadow optimization within battery, inverter, and grid import constraints; live dispatch DISABLED";
        }

        return store.savePlan(new SolarBessOptimizationPlan(
                newPlanId(),
                snapshot.organizationId(),
                snapshot.siteId(),
                snapshot.id(),
                status,
                target,
                expectedImport,
                boundsOk,
                inverterOk,
                gridOk,
                false,
                rationale,
                1,
                now,
                now
        ));
    }

    public void dispatchLiveSetpoint(String planId) {
        if (DISPATCH_MODE == SolarBessDispatchMode.DISABLED) {
            throw new IllegalStateException(
                    "Solar/BESS dispatch is DISABLED; shadow planning and safe fallback only"
            );
        }
        throw new UnsupportedOperationException("dispatch not implemented");
    }

    public boolean mayAuthorizePartnerIntegration() {
        return false;
    }

    private static TelemetryFreshness freshness(Long value, Instant observedAt, Instant now) {
        if (value == null) {
            return TelemetryFreshness.MISSING;
        }
        if (observedAt.isBefore(now.minus(TELEMETRY_STALE_AFTER))) {
            return TelemetryFreshness.STALE;
        }
        return TelemetryFreshness.FRESH;
    }

    private static int cappedImport(int demandWatts, Integer capWatts) {
        int demand = Math.max(0, demandWatts);
        if (capWatts == null) {
            return demand;
        }
        return Math.min(demand, Math.max(0, capWatts));
    }

    private static String newSnapshotId() {
        return "sbs_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static String newPlanId() {
        return "sbp_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
