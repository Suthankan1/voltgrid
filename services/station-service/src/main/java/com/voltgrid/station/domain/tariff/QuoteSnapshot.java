package com.voltgrid.station.domain.tariff;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Immutable pre-session quote. Billing must use this snapshot, not a later tariff edit.
 */
public record QuoteSnapshot(
        String id,
        String organizationId,
        String siteId,
        String stationId,
        Integer evseId,
        String tariffVersionId,
        Instant quotedAt,
        String timezone,
        String currency,
        RoundingPolicy roundingPolicy,
        List<TariffComponent> components,
        SessionUsage usage,
        BillCalculation bill
) {
    public QuoteSnapshot {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(tariffVersionId, "tariffVersionId");
        Objects.requireNonNull(quotedAt, "quotedAt");
        Objects.requireNonNull(timezone, "timezone");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(roundingPolicy, "roundingPolicy");
        Objects.requireNonNull(components, "components");
        Objects.requireNonNull(usage, "usage");
        Objects.requireNonNull(bill, "bill");
        if (!TariffVersion.CURRENCY_LKR.equals(currency)) {
            throw new IllegalArgumentException("Only LKR currency is supported");
        }
        components = List.copyOf(components);
    }
}
