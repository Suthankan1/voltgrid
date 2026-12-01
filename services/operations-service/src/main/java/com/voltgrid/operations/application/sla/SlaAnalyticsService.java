package com.voltgrid.operations.application.sla;

import com.voltgrid.operations.domain.sla.PublicUptimeClaimMode;
import com.voltgrid.operations.domain.sla.SlaMetricSnapshot;
import com.voltgrid.operations.domain.sla.SlaMetricType;
import com.voltgrid.operations.domain.sla.SlaObservationWindow;
import com.voltgrid.operations.domain.sla.SlaScopeType;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * OPS-04 SLA analytics foundation.
 * Zero denominator never becomes 100%; {@link PublicUptimeClaimMode#DISABLED}.
 */
@Service
public class SlaAnalyticsService {

    public static final PublicUptimeClaimMode PUBLIC_UPTIME_CLAIM_MODE = PublicUptimeClaimMode.DISABLED;
    public static final int MIN_SAMPLE_FOR_CLAIM = 1;

    private final SlaAnalyticsStore store;
    private final Clock clock;

    public SlaAnalyticsService(SlaAnalyticsStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public PublicUptimeClaimMode publicUptimeClaimMode() {
        return PUBLIC_UPTIME_CLAIM_MODE;
    }

    public SlaObservationWindow openWindow(
            String organizationId,
            SlaScopeType scopeType,
            String scopeId,
            Instant windowStart,
            Instant windowEnd,
            String timezone
    ) {
        requireNonBlank(organizationId, "organizationId");
        Objects.requireNonNull(scopeType, "scopeType");
        Objects.requireNonNull(windowStart, "windowStart");
        Objects.requireNonNull(windowEnd, "windowEnd");
        requireNonBlank(timezone, "timezone");
        Instant now = clock.instant();
        return store.saveWindow(new SlaObservationWindow(
                "slaw_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                scopeType,
                scopeId == null || scopeId.isBlank() ? null : scopeId.trim(),
                windowStart,
                windowEnd,
                timezone.trim(),
                now
        ));
    }

    public SlaMetricSnapshot computeRatioMetric(
            String windowId,
            SlaMetricType metricType,
            long numerator,
            long denominator,
            String provenance
    ) {
        SlaObservationWindow window = store.findWindow(windowId)
                .orElseThrow(() -> new IllegalArgumentException("Window not found"));
        requireNonBlank(provenance, "provenance");
        Objects.requireNonNull(metricType, "metricType");
        if (metricType == SlaMetricType.MTTR_SECONDS) {
            throw new IllegalArgumentException("Use computeMttr for MTTR_SECONDS");
        }
        if (numerator < 0 || denominator < 0) {
            throw new IllegalArgumentException("counts must be >= 0");
        }

        Integer ratioBps = null;
        boolean insufficient = denominator == 0 || denominator < MIN_SAMPLE_FOR_CLAIM;
        if (!insufficient) {
            ratioBps = (int) Math.min(10_000L, Math.round((numerator * 10_000.0d) / denominator));
        }

        Instant now = clock.instant();
        return store.saveMetric(new SlaMetricSnapshot(
                "slam_" + UUID.randomUUID().toString().replace("-", ""),
                window.organizationId(),
                window.id(),
                metricType,
                numerator,
                denominator,
                ratioBps,
                (int) Math.min(Integer.MAX_VALUE, denominator),
                insufficient,
                provenance.trim(),
                now
        ));
    }

    public SlaMetricSnapshot computeMttr(
            String windowId,
            long totalRepairSeconds,
            long outageCount,
            String provenance
    ) {
        SlaObservationWindow window = store.findWindow(windowId)
                .orElseThrow(() -> new IllegalArgumentException("Window not found"));
        requireNonBlank(provenance, "provenance");
        if (totalRepairSeconds < 0 || outageCount < 0) {
            throw new IllegalArgumentException("counts must be >= 0");
        }
        Integer ratioBps = null; // unused for MTTR; store average seconds in numerator when sufficient
        boolean insufficient = outageCount == 0;
        long averageSeconds = insufficient ? 0 : totalRepairSeconds / outageCount;
        Instant now = clock.instant();
        return store.saveMetric(new SlaMetricSnapshot(
                "slam_" + UUID.randomUUID().toString().replace("-", ""),
                window.organizationId(),
                window.id(),
                SlaMetricType.MTTR_SECONDS,
                averageSeconds,
                outageCount,
                ratioBps,
                (int) Math.min(Integer.MAX_VALUE, outageCount),
                insufficient,
                provenance.trim(),
                now
        ));
    }

    public boolean mayPublishPublicUptimeClaim(SlaMetricSnapshot snapshot) {
        if (PUBLIC_UPTIME_CLAIM_MODE == PublicUptimeClaimMode.DISABLED) {
            return false;
        }
        return snapshot.claimedRatioBps().isPresent();
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
