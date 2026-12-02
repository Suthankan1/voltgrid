package com.voltgrid.operations.application.sla;

import com.voltgrid.operations.domain.sla.SlaMetricSnapshot;
import com.voltgrid.operations.domain.sla.SlaMetricType;
import com.voltgrid.operations.domain.sla.SlaObservationWindow;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static com.voltgrid.operations.application.OperationsCollectionBounds.MAX_LIST_ROWS;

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
        metrics.put(snapshot.windowId() + "|" + snapshot.metricType(), snapshot);
        return snapshot;
    }

    @Override
    public Optional<SlaMetricSnapshot> findMetric(String windowId, SlaMetricType metricType) {
        return Optional.ofNullable(metrics.get(windowId + "|" + metricType));
    }

    @Override
    public List<SlaMetricSnapshot> listMetrics(String organizationId) {
        List<SlaMetricSnapshot> result = new ArrayList<>();
        for (SlaMetricSnapshot snapshot : metrics.values()) {
            if (snapshot.organizationId().equals(organizationId)) {
                result.add(snapshot);
            }
        }
        result.sort(Comparator.comparing(SlaMetricSnapshot::computedAt).thenComparing(SlaMetricSnapshot::id));
        return List.copyOf(result.subList(0, Math.min(result.size(), MAX_LIST_ROWS)));
    }
}
