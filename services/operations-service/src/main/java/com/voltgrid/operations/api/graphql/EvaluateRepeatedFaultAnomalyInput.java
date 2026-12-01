package com.voltgrid.operations.api.graphql;

public record EvaluateRepeatedFaultAnomalyInput(
        String organizationId,
        String stationId,
        Integer evseId,
        String faultCode,
        Integer occurrences
) {
}
