package com.voltgrid.operations.api.graphql;

public record OpenSlaObservationWindowInput(
        String organizationId,
        String scopeType,
        String scopeId,
        String windowStart,
        String windowEnd,
        String timezone
) {
}
