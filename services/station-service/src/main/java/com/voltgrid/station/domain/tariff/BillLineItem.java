package com.voltgrid.station.domain.tariff;

import java.math.BigDecimal;
import java.util.Objects;

public record BillLineItem(
        String code,
        TariffComponentType componentType,
        BigDecimal quantity,
        BigDecimal unitPriceLkr,
        BigDecimal amountLkr
) {
    public BillLineItem {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(componentType, "componentType");
        Objects.requireNonNull(quantity, "quantity");
        Objects.requireNonNull(unitPriceLkr, "unitPriceLkr");
        Objects.requireNonNull(amountLkr, "amountLkr");
    }
}
