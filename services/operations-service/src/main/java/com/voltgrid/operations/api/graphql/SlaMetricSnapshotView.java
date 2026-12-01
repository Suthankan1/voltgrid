package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.sla.SlaAnalyticsService;
import com.voltgrid.operations.domain.sla.SlaMetricSnapshot;

public record SlaMetricSnapshotView(
        String id,
        String organizationId,
        String windowId,
        String metricType,
        double numerator,
        double denominator,
        Integer ratioBps,
        int sampleSize,
        boolean insufficientData,
        String provenance,
        String computedAt,
        boolean publicUptimeClaimAllowed
) {
    public static SlaMetricSnapshotView from(SlaMetricSnapshot snapshot, SlaAnalyticsService service) {
        return new SlaMetricSnapshotView(
                snapshot.id(),
                snapshot.organizationId(),
                snapshot.windowId(),
                snapshot.metricType().name(),
                snapshot.numerator(),
                snapshot.denominator(),
                snapshot.ratioBps(),
                snapshot.sampleSize(),
                snapshot.insufficientData(),
                snapshot.provenance(),
                snapshot.computedAt().toString(),
                service.mayPublishPublicUptimeClaim(snapshot)
        );
    }
}
