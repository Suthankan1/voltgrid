package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.tariff.TariffComponent;

import java.math.BigDecimal;

public record TariffComponentView(
        String type,
        BigDecimal unitPriceLkr,
        Integer taxBps
) {
    public static TariffComponentView from(TariffComponent component) {
        return new TariffComponentView(
                component.type().name(),
                component.unitPriceLkr(),
                component.taxBps()
        );
    }
}
