package com.voltgrid.station.api.graphql;

public record JoinWaitlistInput(
        String organizationId,
        String stationId,
        Integer evseId,
        Integer historicalSessionSamples,
        Integer medianSessionSeconds
) {
}
