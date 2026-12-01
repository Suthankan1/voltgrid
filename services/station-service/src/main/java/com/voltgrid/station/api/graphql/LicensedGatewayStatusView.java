package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.gateway.LicensedGatewayService;
import com.voltgrid.station.domain.gateway.GatewayLiveMode;
import com.voltgrid.station.domain.gateway.GatewayPaymentOption;

import java.util.List;

public record LicensedGatewayStatusView(
        String liveMode,
        boolean liveCaptureAllowed,
        boolean sandboxIntentsAllowed,
        boolean panCvvAccepted,
        List<GatewayPaymentOption> compliantPaymentOptions
) {
    public static LicensedGatewayStatusView current() {
        GatewayLiveMode mode = LicensedGatewayService.LIVE_MODE;
        return new LicensedGatewayStatusView(
                mode.name(),
                mode != GatewayLiveMode.DISABLED,
                true,
                false,
                List.copyOf(LicensedGatewayService.COMPLIANT_OPTIONS)
        );
    }
}
