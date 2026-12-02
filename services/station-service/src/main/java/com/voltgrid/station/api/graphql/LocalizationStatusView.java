package com.voltgrid.station.api.graphql;

import java.util.List;

public record LocalizationStatusView(
        String translationReviewStatus,
        boolean nativeReviewClaimed,
        String defaultLocale,
        List<String> supportedLocales,
        boolean catalogReadsAllowed
) {
}
