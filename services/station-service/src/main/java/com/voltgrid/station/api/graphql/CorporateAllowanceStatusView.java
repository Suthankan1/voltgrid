package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.fleet.CorporateAllowanceService;
import com.voltgrid.station.domain.fleet.AllowanceSettlementMode;

public record CorporateAllowanceStatusView(
        String settlementMode,
        boolean settlementEnabled
) {
    public static CorporateAllowanceStatusView current() {
        return new CorporateAllowanceStatusView(
                CorporateAllowanceService.SETTLEMENT_MODE.name(),
                CorporateAllowanceService.SETTLEMENT_MODE != AllowanceSettlementMode.DISABLED
        );
    }
}
