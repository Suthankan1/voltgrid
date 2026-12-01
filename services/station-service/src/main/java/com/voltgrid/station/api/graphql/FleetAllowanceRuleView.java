package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.fleet.AllowanceRuleStatus;
import com.voltgrid.station.domain.fleet.AllowanceScopeType;
import com.voltgrid.station.domain.fleet.FleetAllowanceRule;

public record FleetAllowanceRuleView(
        String id,
        String organizationId,
        String fleetId,
        int version,
        String currency,
        String periodTimezone,
        String periodStart,
        String periodEnd,
        int budgetMinor,
        AllowanceScopeType scopeType,
        String scopeId,
        AllowanceRuleStatus status,
        String createdAt
) {
    public static FleetAllowanceRuleView from(FleetAllowanceRule rule) {
        return new FleetAllowanceRuleView(
                rule.id(),
                rule.organizationId(),
                rule.fleetId(),
                rule.version(),
                rule.currency(),
                rule.periodTimezone(),
                rule.periodStart().toString(),
                rule.periodEnd().toString(),
                Math.toIntExact(rule.budgetMinor()),
                rule.scopeType(),
                rule.scopeId(),
                rule.status(),
                rule.createdAt().toString()
        );
    }
}
