package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.vehicle.CompatibilityDecision;

public record EvseCompatibilityResultView(
        String decision,
        boolean chargeCurveClaimAllowed,
        boolean arrivalRangeClaimAllowed,
        String detail
) {
    public static EvseCompatibilityResultView from(CompatibilityDecision decision) {
        String detail = switch (decision) {
            case COMPATIBLE -> "Standards/power known and matching; no charge curve or range claim";
            case INCOMPATIBLE -> "Known mismatch between vehicle and EVSE connector metadata";
            case UNKNOWN -> "Insufficient metadata; compatibility not claimed";
        };
        return new EvseCompatibilityResultView(decision.name(), false, false, detail);
    }
}
