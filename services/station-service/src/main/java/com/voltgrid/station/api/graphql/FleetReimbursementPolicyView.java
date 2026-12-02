package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.fleet.FleetReimbursementPolicy;
import com.voltgrid.station.domain.fleet.ReimbursementChargingType;

public record FleetReimbursementPolicyView(
        String id,
        String organizationId,
        String fleetId,
        int version,
        ReimbursementChargingType chargingType,
        String currency,
        int rateMinorPerKwh,
        String status,
        String effectiveFrom,
        String effectiveTo,
        String createdAt
) {
    public static FleetReimbursementPolicyView from(FleetReimbursementPolicy policy) {
        return new FleetReimbursementPolicyView(
                policy.id(),
                policy.organizationId(),
                policy.fleetId(),
                policy.version(),
                policy.chargingType(),
                policy.currency(),
                Math.toIntExact(policy.rateMinorPerKwh()),
                policy.status(),
                policy.effectiveFrom().toString(),
                policy.effectiveTo() == null ? null : policy.effectiveTo().toString(),
                policy.createdAt().toString()
        );
    }
}
