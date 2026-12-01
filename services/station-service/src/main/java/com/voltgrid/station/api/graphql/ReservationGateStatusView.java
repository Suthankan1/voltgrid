package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.reservation.ReservationService;
import com.voltgrid.station.domain.reservation.ChargerConfirmedReservationMode;

public record ReservationGateStatusView(
        String chargerConfirmedMode,
        boolean chargerConfirmedEnabled,
        boolean paymentCaptureEnabled,
        String defaultFeeDisclosure
) {
    public static ReservationGateStatusView current() {
        return new ReservationGateStatusView(
                ReservationService.CHARGER_CONFIRMED_MODE.name(),
                ReservationService.CHARGER_CONFIRMED_MODE != ChargerConfirmedReservationMode.DISABLED,
                false,
                ReservationService.DEFAULT_FEE_DISCLOSURE
        );
    }
}
