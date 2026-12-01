package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.tariff.BillLineItem;

import java.math.BigDecimal;

public record TariffBillLineItemView(
        String code,
        String componentType,
        BigDecimal quantity,
        BigDecimal unitPriceLkr,
        BigDecimal amountLkr
) {
    public static TariffBillLineItemView from(BillLineItem item) {
        return new TariffBillLineItemView(
                item.code(),
                item.componentType().name(),
                item.quantity(),
                item.unitPriceLkr(),
                item.amountLkr()
        );
    }
}
