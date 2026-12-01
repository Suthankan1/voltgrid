package com.voltgrid.station.domain.session;

import java.math.BigDecimal;

public record DeliveredEnergyResult(
        DeliveredEnergyStatus status,
        BigDecimal deliveredEnergyKwh,
        String detail
) {
    public static DeliveredEnergyResult unknown(String detail) {
        return new DeliveredEnergyResult(DeliveredEnergyStatus.UNKNOWN, null, detail);
    }

    public static DeliveredEnergyResult uncertain(String detail) {
        return new DeliveredEnergyResult(DeliveredEnergyStatus.UNCERTAIN, null, detail);
    }

    public static DeliveredEnergyResult known(BigDecimal kwh, String detail) {
        return new DeliveredEnergyResult(DeliveredEnergyStatus.KNOWN, kwh, detail);
    }
}
