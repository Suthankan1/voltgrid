package com.voltgrid.station.application.vehicle;

import com.voltgrid.station.domain.evse.ConnectorCapability;
import com.voltgrid.station.domain.evse.ConnectorPowerType;
import com.voltgrid.station.domain.vehicle.CompatibilityDecision;
import com.voltgrid.station.domain.vehicle.DriverVehicle;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Objects;

/**
 * DRV-03 deterministic compatibility. Missing metadata → UNKNOWN (not zero / not invented).
 * Never claims charge curve, arrival range, or guaranteed speed.
 */
@Service
public class EvseCompatibilityService {

    public CompatibilityDecision evaluate(DriverVehicle vehicle, ConnectorCapability evseConnector) {
        Objects.requireNonNull(vehicle, "vehicle");
        Objects.requireNonNull(evseConnector, "evseConnector");

        String vehicleStandard = normalize(vehicle.connectorStandard());
        String evseStandard = normalize(evseConnector.connectorStandard());
        ConnectorPowerType vehiclePower = vehicle.powerType();
        ConnectorPowerType evsePower = evseConnector.powerType();

        boolean standardKnown = vehicleStandard != null && evseStandard != null;
        boolean powerKnown = vehiclePower != null && evsePower != null;

        if (!standardKnown && !powerKnown) {
            return CompatibilityDecision.UNKNOWN;
        }

        if (standardKnown && !vehicleStandard.equals(evseStandard)) {
            return CompatibilityDecision.INCOMPATIBLE;
        }
        if (powerKnown && vehiclePower != evsePower) {
            return CompatibilityDecision.INCOMPATIBLE;
        }
        if (standardKnown && powerKnown) {
            return CompatibilityDecision.COMPATIBLE;
        }
        // One dimension known and matching, the other unknown → UNKNOWN (not guaranteed).
        return CompatibilityDecision.UNKNOWN;
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }
}
