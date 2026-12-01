package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.fleet.CorporateAllowanceService;

public record FleetAllowanceAvailableView(
        String ruleId,
        int availableMinor,
        String settlementMode
) {
    public static FleetAllowanceAvailableView of(String ruleId, long availableMinor) {
        return new FleetAllowanceAvailableView(
                ruleId,
                Math.toIntExact(availableMinor),
                CorporateAllowanceService.SETTLEMENT_MODE.name()
        );
    }
}
