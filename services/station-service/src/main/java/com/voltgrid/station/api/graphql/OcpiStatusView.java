package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.ocpi.OcpiReadinessService;
import com.voltgrid.station.domain.ocpi.OcpiActivationMode;

import java.util.List;

public record OcpiStatusView(
        String activationMode,
        String targetVersion,
        String compatVersion,
        boolean livePartnerSyncAllowed,
        boolean sandboxNegotiationAllowed,
        List<String> advertisedModules
) {
    public static OcpiStatusView current() {
        OcpiActivationMode mode = OcpiReadinessService.ACTIVATION_MODE;
        return new OcpiStatusView(
                mode.name(),
                OcpiReadinessService.TARGET_VERSION,
                OcpiReadinessService.COMPAT_VERSION,
                mode != OcpiActivationMode.DISABLED,
                true,
                List.copyOf(OcpiReadinessService.ADVERTISED_MODULES)
        );
    }
}
