package com.voltgrid.station.api.graphql;

public record CancelReservationInput(
        String organizationId,
        String reservationId,
        String reason
) {
}
