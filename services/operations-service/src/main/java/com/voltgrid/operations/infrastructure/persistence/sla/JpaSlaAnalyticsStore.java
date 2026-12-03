package com.voltgrid.operations.infrastructure.persistence.sla;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.application.sla.SlaAnalyticsStore;
import com.voltgrid.operations.domain.sla.SlaMetricSnapshot;
import com.voltgrid.operations.domain.sla.SlaMetricType;
import com.voltgrid.operations.domain.sla.SlaObservationWindow;
import com.voltgrid.operations.domain.sla.SlaScopeType;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable OPS-04 SLA analytics store on Flyway V11 tables.
 * Public uptime claims remain DISABLED at {@code SlaAnalyticsService}.
 */
@Component
public class JpaSlaAnalyticsStore implements SlaAnalyticsStore {

    private final SlaObservationWindowJpaRepository windows;
    private final SlaMetricSnapshotJpaRepository metrics;

    public JpaSlaAnalyticsStore(
            SlaObservationWindowJpaRepository windows,
            SlaMetricSnapshotJpaRepository metrics
    ) {
        this.windows = windows;
        this.metrics = metrics;
    }

    @Override
    @Transactional
    public SlaObservationWindow saveWindow(SlaObservationWindow window) {
        return toDomain(windows.saveAndFlush(fromDomain(window)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SlaObservationWindow> findWindow(String windowId) {
        return windows.findById(windowId).map(JpaSlaAnalyticsStore::toDomain);
    }

    @Override
    @Transactional
    public SlaMetricSnapshot saveMetric(SlaMetricSnapshot snapshot) {
        Optional<SlaMetricSnapshotEntity> existing = metrics.findByWindowIdAndMetricType(
                snapshot.windowId(),
                snapshot.metricType().name()
        );
        if (existing.isPresent()) {
            SlaMetricSnapshotEntity entity = existing.get();
            entity.replaceSnapshot(
                    snapshot.numerator(),
                    snapshot.denominator(),
                    snapshot.ratioBps(),
                    snapshot.sampleSize(),
                    snapshot.insufficientData(),
                    snapshot.provenance(),
                    snapshot.computedAt()
            );
            return toDomain(metrics.saveAndFlush(entity));
        }
        return toDomain(metrics.saveAndFlush(fromDomain(snapshot)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SlaMetricSnapshot> findMetric(String windowId, SlaMetricType metricType) {
        return metrics.findByWindowIdAndMetricType(windowId, metricType.name())
                .map(JpaSlaAnalyticsStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SlaMetricSnapshot> listMetricPage(String organizationId, CollectionPosition after, int limit) {
        var rows = after == null
                ? metrics.findByOrganizationIdOrderByComputedAtAscIdAsc(organizationId, Limit.of(limit))
                : metrics.findPageAfter(organizationId, after.timestamp(), after.id(), limit);
        return rows.stream()
                .map(JpaSlaAnalyticsStore::toDomain)
                .toList();
    }

    private static SlaObservationWindow toDomain(SlaObservationWindowEntity entity) {
        return new SlaObservationWindow(
                entity.getId(),
                entity.getOrganizationId(),
                SlaScopeType.valueOf(entity.getScopeType()),
                entity.getScopeId(),
                entity.getWindowStart(),
                entity.getWindowEnd(),
                entity.getTimezone(),
                entity.getCreatedAt()
        );
    }

    private static SlaObservationWindowEntity fromDomain(SlaObservationWindow window) {
        return new SlaObservationWindowEntity(
                window.id(),
                window.organizationId(),
                window.scopeType().name(),
                window.scopeId(),
                window.windowStart(),
                window.windowEnd(),
                window.timezone(),
                window.createdAt()
        );
    }

    private static SlaMetricSnapshot toDomain(SlaMetricSnapshotEntity entity) {
        return new SlaMetricSnapshot(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getWindowId(),
                SlaMetricType.valueOf(entity.getMetricType()),
                entity.getNumerator(),
                entity.getDenominator(),
                entity.getRatioBps(),
                entity.getSampleSize(),
                entity.isInsufficientData(),
                entity.getProvenance(),
                entity.getComputedAt()
        );
    }

    private static SlaMetricSnapshotEntity fromDomain(SlaMetricSnapshot snapshot) {
        return new SlaMetricSnapshotEntity(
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
                snapshot.computedAt()
        );
    }
}
