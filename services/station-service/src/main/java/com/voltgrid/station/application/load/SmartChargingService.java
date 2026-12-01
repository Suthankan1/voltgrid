package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.SmartChargingDispatchMode;
import com.voltgrid.station.domain.load.SmartChargingSchedule;
import com.voltgrid.station.domain.load.SmartChargingScheduleStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * ENR-02 smart charging schedule foundation.
 * {@link SmartChargingDispatchMode#DISABLED}; readiness never guaranteed; site limit never exceeded.
 */
@Service
public class SmartChargingService {

    public static final SmartChargingDispatchMode DISPATCH_MODE = SmartChargingDispatchMode.DISABLED;
    /** Rough Wh per amp-hour at ~230V single-phase equivalent for feasibility estimate. */
    public static final long WH_PER_AMP_HOUR = 230L;

    private final SmartChargingStore store;
    private final Clock clock;

    public SmartChargingService(SmartChargingStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public SmartChargingDispatchMode dispatchMode() {
        return DISPATCH_MODE;
    }

    public SmartChargingSchedule plan(
            String organizationId,
            String siteId,
            String stationId,
            int evseId,
            String vehicleId,
            Instant departureAt,
            long energyNeedWh,
            int siteLimitAmps,
            int requestedAmps,
            boolean socKnown
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(siteId, "siteId");
        requireNonBlank(stationId, "stationId");
        Objects.requireNonNull(departureAt, "departureAt");
        if (evseId <= 0 || energyNeedWh <= 0 || siteLimitAmps <= 0 || requestedAmps <= 0) {
            throw new IllegalArgumentException("numeric fields must be > 0");
        }
        if (requestedAmps > siteLimitAmps) {
            throw new IllegalArgumentException("requestedAmps exceeds validated site limit");
        }

        Instant now = clock.instant();
        if (!departureAt.isAfter(now)) {
            return store.save(new SmartChargingSchedule(
                    newId(), organizationId.trim(), siteId.trim(), stationId.trim(), evseId, vehicleId,
                    departureAt, energyNeedWh, siteLimitAmps, requestedAmps,
                    SmartChargingScheduleStatus.INFEASIBLE,
                    "Departure is not in the future", false, 1, now, now
            ));
        }

        long hoursAvailable = Math.max(1, Duration.between(now, departureAt).toHours());
        long deliverableWh = requestedAmps * WH_PER_AMP_HOUR * hoursAvailable;
        boolean feasible = deliverableWh >= energyNeedWh;
        String note;
        if (!socKnown) {
            note = feasible
                    ? "Schedule feasible under amp/time estimate; SoC unknown so readiness not guaranteed"
                    : "Infeasible under amp/time estimate; SoC unknown so readiness not guaranteed";
        } else {
            note = feasible
                    ? "Schedule feasible under amp/time estimate; readiness still not guaranteed"
                    : "Infeasible: energy need exceeds deliverable energy before departure";
        }

        return store.save(new SmartChargingSchedule(
                newId(), organizationId.trim(), siteId.trim(), stationId.trim(), evseId, vehicleId,
                departureAt, energyNeedWh, siteLimitAmps, requestedAmps,
                feasible ? SmartChargingScheduleStatus.FEASIBLE : SmartChargingScheduleStatus.INFEASIBLE,
                note, false, 1, now, now
        ));
    }

    public SmartChargingSchedule overrideWithinLimit(String scheduleId, int newAmps) {
        SmartChargingSchedule current = store.findById(scheduleId)
                .orElseThrow(() -> new IllegalArgumentException("Schedule not found"));
        if (newAmps <= 0) {
            throw new IllegalArgumentException("newAmps must be > 0");
        }
        if (newAmps > current.siteLimitAmps()) {
            throw new IllegalArgumentException("override exceeds validated site limit");
        }
        Instant now = clock.instant();
        store.save(new SmartChargingSchedule(
                current.id(), current.organizationId(), current.siteId(), current.stationId(),
                current.evseId(), current.vehicleId(), current.departureAt(), current.energyNeedWh(),
                current.siteLimitAmps(), current.plannedAmps(), SmartChargingScheduleStatus.SUPERSEDED,
                current.feasibilityNote(), false, current.version(), current.createdAt(), now
        ));
        return plan(
                current.organizationId(), current.siteId(), current.stationId(), current.evseId(),
                current.vehicleId(), current.departureAt(), current.energyNeedWh(),
                current.siteLimitAmps(), newAmps, true
        );
    }

    public void dispatchLiveProfile(String scheduleId) {
        if (DISPATCH_MODE == SmartChargingDispatchMode.DISABLED) {
            throw new IllegalStateException(
                    "Smart charging dispatch is DISABLED; schedule planning only; readiness not guaranteed"
            );
        }
        throw new UnsupportedOperationException("dispatch not implemented");
    }

    public boolean mayClaimReadinessGuarantee(SmartChargingSchedule schedule) {
        return false;
    }

    private static String newId() {
        return "scs_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
