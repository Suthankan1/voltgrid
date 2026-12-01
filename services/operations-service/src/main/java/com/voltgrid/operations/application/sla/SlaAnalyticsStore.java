package com.voltgrid.operations.application.sla;

import com.voltgrid.operations.domain.sla.SlaMetricSnapshot;
import com.voltgrid.operations.domain.sla.SlaMetricType;
import com.voltgrid.operations.domain.sla.SlaObservationWindow;

import java.util.List;
import java.util.Optional;

public interface SlaAnalyticsStore {

    SlaObservationWindow saveWindow(SlaObservationWindow window);

    Optional<SlaObservationWindow> findWindow(String windowId);

    SlaMetricSnapshot saveMetric(SlaMetricSnapshot snapshot);

    Optional<SlaMetricSnapshot> findMetric(String windowId, SlaMetricType metricType);

    List<SlaMetricSnapshot> listMetrics(String organizationId);
}
