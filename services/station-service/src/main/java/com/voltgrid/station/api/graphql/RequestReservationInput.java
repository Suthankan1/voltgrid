package com.voltgrid.station.api.graphql;

public record RequestReservationInput(
        String organizationId,
        String stationId,
        Integer evseId,
        String windowStart,
        String windowEnd,
        String idempotencyKey,
        Boolean capabilityOk
) {
}
