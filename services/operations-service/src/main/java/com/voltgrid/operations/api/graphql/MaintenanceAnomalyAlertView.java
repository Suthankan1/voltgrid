package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.domain.maintenance.MaintenanceAnomalyAlert;

public record MaintenanceAnomalyAlertView(
        String id,
        String organizationId,
        String stationId,
        Integer evseId,
        String ruleCode,
        String severity,
        String evidence,
        int sampleSize,
        String mode,
        String reviewStatus,
        String createdAt,
        String reviewedAt,
        boolean automatedShutdownAllowed
) {
    public static MaintenanceAnomalyAlertView from(MaintenanceAnomalyAlert alert) {
        return new MaintenanceAnomalyAlertView(
                alert.id(),
                alert.organizationId(),
                alert.stationId(),
                alert.evseId(),
                alert.ruleCode(),
                alert.severity().name(),
                alert.evidence(),
                alert.sampleSize(),
                alert.mode().name(),
                alert.reviewStatus().name(),
                alert.createdAt().toString(),
                alert.reviewedAt() == null ? null : alert.reviewedAt().toString(),
                false
        );
    }
}
