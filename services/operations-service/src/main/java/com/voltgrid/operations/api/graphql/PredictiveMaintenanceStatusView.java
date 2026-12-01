package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.maintenance.PredictiveMaintenanceService;
import com.voltgrid.operations.domain.maintenance.AnomalyAlertMode;

public record PredictiveMaintenanceStatusView(
        String automatedShutdownMode,
        boolean automatedShutdownAllowed,
        String alertMode
) {
    public static PredictiveMaintenanceStatusView current() {
        return new PredictiveMaintenanceStatusView(
                PredictiveMaintenanceService.AUTOMATED_SHUTDOWN_MODE.name(),
                false,
                AnomalyAlertMode.SHADOW.name()
        );
    }
}
