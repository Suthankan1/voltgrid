package com.voltgrid.operations.domain.maintenance;

import java.time.Instant;
import java.util.Objects;

public record MaintenanceAnomalyAlert(
        String id,
        String organizationId,
        String stationId,
        Integer evseId,
        String ruleCode,
        AnomalySeverity severity,
        String evidence,
        int sampleSize,
        AnomalyAlertMode mode,
        AnomalyReviewStatus reviewStatus,
        Instant createdAt,
        Instant reviewedAt
) {
    public MaintenanceAnomalyAlert {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(stationId, "stationId");
        Objects.requireNonNull(ruleCode, "ruleCode");
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(evidence, "evidence");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(reviewStatus, "reviewStatus");
        Objects.requireNonNull(createdAt, "createdAt");
        if (sampleSize < 0) {
            throw new IllegalArgumentException("sampleSize must be >= 0");
        }
        if (mode != AnomalyAlertMode.SHADOW) {
            throw new IllegalArgumentException("only SHADOW mode is allowed in this foundation");
        }
    }
}
