package com.voltgrid.station.api.graphql;

public record CreateFleetAllowanceRuleInput(
        String organizationId,
        String fleetId,
        Integer budgetMinor,
        String periodStart,
        String periodEnd,
        String scopeType,
        String scopeId
) {
}
