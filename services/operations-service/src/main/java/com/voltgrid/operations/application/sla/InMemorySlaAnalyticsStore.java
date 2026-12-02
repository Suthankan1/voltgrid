package com.voltgrid.operations.application.sla;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.domain.sla.SlaMetricSnapshot;
import com.voltgrid.operations.domain.sla.SlaMetricType;
import com.voltgrid.operations.domain.sla.SlaObservationWindow;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaSlaAnalyticsStore}.
 */
public class InMemorySlaAnalyticsStore implements SlaAnalyticsStore {

    private final Map<String, SlaObservationWindow> windows = new ConcurrentHashMap<>();
    private final Map<String, SlaMetricSnapshot> metrics = new ConcurrentHashMap<>();

    @Override
    public SlaObservationWindow saveWindow(SlaObservationWindow window) {
        windows.put(window.id(), window);
        return window;
    }

    @Override
    public Optional<SlaObservationWindow> findWindow(String windowId) {
        return Optional.ofNullable(windows.get(windowId));
    }

    @Override
    public SlaMetricSnapshot saveMetric(SlaMetricSnapshot snapshot) {
        return metrics.compute(snapshot.windowId() + "|" + snapshot.metricType(), (key, previous) ->
                previous == null ? snapshot : new SlaMetricSnapshot(
                        previous.id(), previous.organizationId(), previous.windowId(), previous.metricType(),
                        snapshot.numerator(), snapshot.denominator(), snapshot.ratioBps(), snapshot.sampleSize(),
                        snapshot.insufficientData(), snapshot.provenance(), snapshot.computedAt()));
    }

    @Override
    public Optional<SlaMetricSnapshot> findMetric(String windowId, SlaMetricType metricType) {
        return Optional.ofNullable(metrics.get(windowId + "|" + metricType));
    }

    @Override
    public List<SlaMetricSnapshot> listMetricPage(String organizationId, CollectionPosition after, int limit) {
        return metrics.values().stream()
                .filter(metric -> metric.organizationId().equals(organizationId))
                .filter(metric -> after == null || after.isFollowedByAscendingTime(metric.computedAt(), metric.id()))
                .sorted(Comparator.comparing(SlaMetricSnapshot::computedAt).thenComparing(SlaMetricSnapshot::id))
                .limit(limit)
                .toList();
    }
}
