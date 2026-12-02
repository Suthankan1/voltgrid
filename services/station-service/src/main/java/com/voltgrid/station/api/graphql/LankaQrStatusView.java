package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.lankaqr.LankaQrService;
import com.voltgrid.station.domain.lankaqr.LankaQrCaptureMode;

public record LankaQrStatusView(
        String captureMode,
        boolean liveCaptureAllowed,
        boolean sandboxIntentsAllowed
) {
    public static LankaQrStatusView current() {
        LankaQrCaptureMode mode = LankaQrService.CAPTURE_MODE;
        return new LankaQrStatusView(
                mode.name(),
                mode != LankaQrCaptureMode.DISABLED,
                true
        );
    }
}
