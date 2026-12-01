package com.voltgrid.operations.api.graphql;

public record EvaluateStaleTelemetryAnomalyInput(
        String organizationId,
        String stationId,
        Integer evseId,
        Integer consecutiveStaleSamples
) {
}
