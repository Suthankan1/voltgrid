package com.voltgrid.station.api.graphql;

public record PublishSandboxPromotionInput(
        String organizationId,
        String siteId,
        String kind,
        String disclosureText,
        String percentOff,
        String effectiveFrom,
        String effectiveTo
) {
}
