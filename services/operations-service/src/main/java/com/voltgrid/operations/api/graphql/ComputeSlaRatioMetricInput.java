package com.voltgrid.operations.api.graphql;

public record ComputeSlaRatioMetricInput(
        String organizationId,
        String windowId,
        String metricType,
        Double numerator,
        Double denominator,
        String provenance
) {
}
