package com.voltgrid.station.api.graphql;

public record MutateFleetAllowanceInput(
        String organizationId,
        String ruleId,
        Integer amountMinor,
        String operationRef,
        String sessionRef
) {
}
