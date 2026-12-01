package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.tariff.TariffVersion;

import java.util.List;

public record TariffVersionView(
        String id,
        String organizationId,
        String siteId,
        String stationId,
        Integer evseId,
        String scope,
        int version,
        String currency,
        String timezone,
        String roundingPolicy,
        String effectiveFrom,
        String effectiveTo,
        String status,
        List<TariffComponentView> components
) {
    public static TariffVersionView from(TariffVersion version) {
        return new TariffVersionView(
                version.id(),
                version.organizationId(),
                version.siteId(),
                version.stationId(),
                version.evseId(),
                version.scope().name(),
                version.version(),
                version.currency(),
                version.timezone(),
                version.roundingPolicy().name(),
                version.effectiveFrom().toString(),
                version.effectiveTo() == null ? null : version.effectiveTo().toString(),
                version.status().name(),
                version.components().stream().map(TariffComponentView::from).toList()
        );
    }
}
