package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.tariff.QuoteSnapshot;

import java.math.BigDecimal;
import java.util.List;

public record TariffQuoteView(
        String id,
        String organizationId,
        String siteId,
        String stationId,
        Integer evseId,
        String tariffVersionId,
        String quotedAt,
        String timezone,
        String currency,
        String roundingPolicy,
        String billOutcome,
        String reviewReason,
        BigDecimal subtotalLkr,
        BigDecimal taxTotalLkr,
        BigDecimal totalLkr,
        List<TariffBillLineItemView> lineItems,
        boolean paymentCaptureEnabled
) {
    public static TariffQuoteView from(QuoteSnapshot snapshot) {
        return new TariffQuoteView(
                snapshot.id(),
                snapshot.organizationId(),
                snapshot.siteId(),
                snapshot.stationId(),
                snapshot.evseId(),
                snapshot.tariffVersionId(),
                snapshot.quotedAt().toString(),
                snapshot.timezone(),
                snapshot.currency(),
                snapshot.roundingPolicy().name(),
                snapshot.bill().outcome().name(),
                snapshot.bill().reviewReason(),
                snapshot.bill().subtotalLkr(),
                snapshot.bill().taxTotalLkr(),
                snapshot.bill().totalLkr(),
                snapshot.bill().lineItems().stream().map(TariffBillLineItemView::from).toList(),
                false
        );
    }
}
