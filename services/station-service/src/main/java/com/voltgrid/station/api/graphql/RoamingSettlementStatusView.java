package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.roaming.RoamingSettlementService;
import com.voltgrid.station.domain.roaming.RoamingSettlementMode;
import com.voltgrid.station.domain.settlement.RoamingExportMode;

public record RoamingSettlementStatusView(
        String settlementMode,
        String exportMode,
        boolean liveSettlementAllowed,
        boolean partnerExportOrPayoutAllowed,
        boolean sandboxReconcileAllowed
) {
    public static RoamingSettlementStatusView current() {
        RoamingSettlementMode settlement = RoamingSettlementService.SETTLEMENT_MODE;
        RoamingExportMode export = RoamingExportMode.DISABLED;
        return new RoamingSettlementStatusView(
                settlement.name(),
                export.name(),
                settlement != RoamingSettlementMode.DISABLED,
                false,
                true
        );
    }
}
