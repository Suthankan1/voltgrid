package com.voltgrid.station.api.graphql;

public record PublishReimbursementPolicyInput(
        String organizationId,
        String fleetId,
        String chargingType,
        String currency,
        Integer rateMinorPerKwh,
        String effectiveFrom
) {
}
