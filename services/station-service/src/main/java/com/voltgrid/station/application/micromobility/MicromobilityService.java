package com.voltgrid.station.application.micromobility;

import com.voltgrid.station.domain.micromobility.BatterySwapMode;
import com.voltgrid.station.domain.micromobility.MicromobilityCompatibility;
import com.voltgrid.station.domain.micromobility.MicromobilityEvseCapability;
import com.voltgrid.station.domain.micromobility.MicromobilityVehicleClass;
import com.voltgrid.station.domain.micromobility.MicromobilityVehicleProfile;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * MIC-01 micromobility foundation — no passenger-car assumptions.
 * {@link BatterySwapMode#DISABLED}.
 */
@Service
public class MicromobilityService {

    public static final BatterySwapMode BATTERY_SWAP_MODE = BatterySwapMode.DISABLED;

    private final MicromobilityStore store;
    private final Clock clock;

    public MicromobilityService(MicromobilityStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public BatterySwapMode batterySwapMode() {
        return BATTERY_SWAP_MODE;
    }

    public MicromobilityVehicleProfile registerProfile(
            String organizationId,
            String driverSubjectId,
            MicromobilityVehicleClass vehicleClass,
            String connectorType,
            Long batteryCapacityWh,
            Integer maxChargeAmps
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(driverSubjectId, "driverSubjectId");
        requireNonBlank(connectorType, "connectorType");
        Objects.requireNonNull(vehicleClass, "vehicleClass");
        Instant now = clock.instant();
        return store.saveProfile(new MicromobilityVehicleProfile(
                "mmv_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                driverSubjectId.trim(),
                vehicleClass,
                connectorType.trim(),
                batteryCapacityWh,
                maxChargeAmps,
                "ACTIVE",
                now,
                now
        ));
    }

    public MicromobilityEvseCapability registerCapability(
            String organizationId,
            String stationId,
            int evseId,
            MicromobilityVehicleClass supportedVehicleClass,
            String connectorType,
            boolean supportsCharging,
            String capabilitySource,
            Instant verifiedAt
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(stationId, "stationId");
        requireNonBlank(connectorType, "connectorType");
        requireNonBlank(capabilitySource, "capabilitySource");
        Objects.requireNonNull(supportedVehicleClass, "supportedVehicleClass");
        if (evseId <= 0) {
            throw new IllegalArgumentException("evseId must be > 0");
        }
        Instant now = clock.instant();
        return store.saveCapability(new MicromobilityEvseCapability(
                "mmc_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                stationId.trim(),
                evseId,
                supportedVehicleClass,
                connectorType.trim(),
                supportsCharging,
                false, // swap always false
                capabilitySource.trim(),
                verifiedAt,
                verifiedAt == null ? "UNKNOWN" : "ACTIVE",
                now
        ));
    }

    public MicromobilityCompatibility evaluate(
            MicromobilityVehicleProfile profile,
            String stationId,
            int evseId
    ) {
        Objects.requireNonNull(profile, "profile");
        List<MicromobilityEvseCapability> caps = store.listCapabilities(stationId, evseId);
        if (caps.isEmpty()) {
            return MicromobilityCompatibility.UNKNOWN;
        }
        boolean anyCompatible = caps.stream().anyMatch(c ->
                c.supportedVehicleClass() == profile.vehicleClass()
                        && c.connectorType().equalsIgnoreCase(profile.connectorType())
                        && c.supportsCharging()
                        && "ACTIVE".equals(c.status())
        );
        if (anyCompatible) {
            return MicromobilityCompatibility.COMPATIBLE;
        }
        boolean anyUnknown = caps.stream().anyMatch(c -> "UNKNOWN".equals(c.status()));
        return anyUnknown ? MicromobilityCompatibility.UNKNOWN : MicromobilityCompatibility.INCOMPATIBLE;
    }

    public void activateBatterySwap(String capabilityId) {
        if (BATTERY_SWAP_MODE == BatterySwapMode.DISABLED) {
            throw new IllegalStateException(
                    "Battery swap is DISABLED; no swapping claim without compatible authorized hardware"
            );
        }
        throw new UnsupportedOperationException("battery swap not implemented");
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
