package com.voltgrid.station.application.routing;

import com.voltgrid.station.domain.routing.LicensedRoutingProviderMode;
import com.voltgrid.station.domain.routing.RoutePlanRequest;
import com.voltgrid.station.domain.routing.RoutePlanStatus;
import com.voltgrid.station.domain.routing.RoutePlanStop;
import com.voltgrid.station.domain.routing.RouteStopFreshness;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * DRV-07 route planner foundation.
 * Licensed provider DISABLED; synthetic plans never guarantee SoC or charger availability.
 */
@Service
public class RoutePlannerService {

    public static final LicensedRoutingProviderMode PROVIDER_MODE = LicensedRoutingProviderMode.DISABLED;
    public static final String DEFAULT_UNCERTAINTY =
            "Estimates are uncertain; arrival SoC and charger availability are not guaranteed.";

    private final RoutePlannerStore store;
    private final Clock clock;

    public RoutePlannerService(RoutePlannerStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public LicensedRoutingProviderMode providerMode() {
        return PROVIDER_MODE;
    }

    public RoutePlanRequest plan(
            String organizationId,
            String driverSubjectId,
            BigDecimal originLat,
            BigDecimal originLon,
            BigDecimal destLat,
            BigDecimal destLon,
            String vehicleId,
            String connectorType,
            boolean locationConsent,
            boolean connectorCompatible,
            boolean coverageAvailable,
            RouteStopFreshness candidateFreshness
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(driverSubjectId, "driverSubjectId");
        Objects.requireNonNull(originLat, "originLat");
        Objects.requireNonNull(originLon, "originLon");
        Objects.requireNonNull(destLat, "destLat");
        Objects.requireNonNull(destLon, "destLon");

        Instant now = clock.instant();
        String id = "rplan_" + UUID.randomUUID().toString().replace("-", "");

        if (!locationConsent) {
            return store.save(new RoutePlanRequest(
                    id, organizationId.trim(), driverSubjectId.trim(),
                    originLat, originLon, destLat, destLon, vehicleId, connectorType,
                    false, RoutePlanStatus.REJECTED_NO_CONSENT,
                    "Location consent required; " + DEFAULT_UNCERTAINTY,
                    List.of(), now
            ));
        }
        if (!connectorCompatible) {
            return store.save(new RoutePlanRequest(
                    id, organizationId.trim(), driverSubjectId.trim(),
                    originLat, originLon, destLat, destLon, vehicleId, connectorType,
                    true, RoutePlanStatus.REJECTED_INCOMPATIBLE,
                    "Vehicle connector incompatible; " + DEFAULT_UNCERTAINTY,
                    List.of(), now
            ));
        }
        if (!coverageAvailable) {
            return store.save(new RoutePlanRequest(
                    id, organizationId.trim(), driverSubjectId.trim(),
                    originLat, originLon, destLat, destLon, vehicleId, connectorType,
                    true, RoutePlanStatus.REJECTED_NO_COVERAGE,
                    "No verified charger coverage on corridor; " + DEFAULT_UNCERTAINTY,
                    List.of(), now
            ));
        }
        if (PROVIDER_MODE == LicensedRoutingProviderMode.DISABLED) {
            // Synthetic local plan only — never call live provider.
            if (candidateFreshness == RouteStopFreshness.UNAVAILABLE
                    || candidateFreshness == RouteStopFreshness.STALE) {
                return store.save(new RoutePlanRequest(
                        id, organizationId.trim(), driverSubjectId.trim(),
                        originLat, originLon, destLat, destLon, vehicleId, connectorType,
                        true, RoutePlanStatus.REJECTED_NO_COVERAGE,
                        "Candidate charger stale/unavailable; " + DEFAULT_UNCERTAINTY,
                        List.of(), now
                ));
            }
            RoutePlanStop stop = new RoutePlanStop(
                    "rstop_" + UUID.randomUUID().toString().replace("-", ""),
                    0,
                    "SYNTHETIC_MIDPOINT",
                    originLat.add(destLat).divide(BigDecimal.valueOf(2), 6, java.math.RoundingMode.HALF_UP),
                    originLon.add(destLon).divide(BigDecimal.valueOf(2), 6, java.math.RoundingMode.HALF_UP),
                    candidateFreshness == null ? RouteStopFreshness.UNKNOWN : candidateFreshness,
                    null
            );
            return store.save(new RoutePlanRequest(
                    id, organizationId.trim(), driverSubjectId.trim(),
                    originLat, originLon, destLat, destLon, vehicleId, connectorType,
                    true, RoutePlanStatus.PLANNED_SYNTHETIC,
                    "Synthetic plan while licensed provider DISABLED; " + DEFAULT_UNCERTAINTY,
                    List.of(stop), now
            ));
        }
        return store.save(new RoutePlanRequest(
                id, organizationId.trim(), driverSubjectId.trim(),
                originLat, originLon, destLat, destLon, vehicleId, connectorType,
                true, RoutePlanStatus.FAILED_PROVIDER,
                "Provider path not implemented; " + DEFAULT_UNCERTAINTY,
                List.of(), now
        ));
    }

    public boolean mayClaimGuaranteedArrivalSoc(RoutePlanRequest plan) {
        return false;
    }

    public boolean mayClaimGuaranteedChargerAvailability(RoutePlanRequest plan) {
        return false;
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
