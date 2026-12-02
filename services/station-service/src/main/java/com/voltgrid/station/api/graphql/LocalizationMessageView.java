package com.voltgrid.station.api.graphql;

public record LocalizationMessageView(
        String key,
        String text,
        String locale
) {
}
