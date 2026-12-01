package com.voltgrid.operations.api.graphql;

public record ReviewMaintenanceAnomalyAlertInput(
        String organizationId,
        String alertId,
        String reviewStatus
) {
}
