package com.voltgrid.operations.domain.sla;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record SlaMetricSnapshot(
        String id,
        String organizationId,
        String windowId,
        SlaMetricType metricType,
        long numerator,
        long denominator,
        Integer ratioBps,
        int sampleSize,
        boolean insufficientData,
        String provenance,
        Instant computedAt
) {
    public SlaMetricSnapshot {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(windowId, "windowId");
        Objects.requireNonNull(metricType, "metricType");
        Objects.requireNonNull(provenance, "provenance");
        Objects.requireNonNull(computedAt, "computedAt");
        if (numerator < 0 || denominator < 0 || sampleSize < 0) {
            throw new IllegalArgumentException("counts must be >= 0");
        }
        if (denominator == 0) {
            if (ratioBps != null || !insufficientData) {
                throw new IllegalArgumentException(
                        "zero denominator must leave ratio null and insufficientData=true"
                );
            }
        } else if (ratioBps != null && (ratioBps < 0 || ratioBps > 10_000)) {
            throw new IllegalArgumentException("ratioBps out of range");
        }
    }

    public Optional<Integer> claimedRatioBps() {
        if (insufficientData || denominator == 0) {
            return Optional.empty();
        }
        return Optional.ofNullable(ratioBps);
    }
}
