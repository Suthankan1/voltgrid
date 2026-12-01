package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.settlement.SettlementExportService;
import com.voltgrid.station.domain.settlement.RoamingExportMode;

public record SettlementExportStatusView(
        String roamingExportMode,
        boolean roamingExportEnabled,
        int maxExportRows
) {
    public static SettlementExportStatusView current() {
        RoamingExportMode mode = SettlementExportService.ROAMING_EXPORT_MODE;
        return new SettlementExportStatusView(
                mode.name(),
                mode != RoamingExportMode.DISABLED,
                SettlementExportService.MAX_EXPORT_ROWS
        );
    }
}
