package com.voltgrid.operations.application.maintenance;

import com.voltgrid.operations.domain.maintenance.MaintenanceAnomalyAlert;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static com.voltgrid.operations.application.OperationsCollectionBounds.MAX_LIST_ROWS;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaAnomalyAlertStore}.
 */
public class InMemoryAnomalyAlertStore implements AnomalyAlertStore {

    private final Map<String, MaintenanceAnomalyAlert> byId = new ConcurrentHashMap<>();

    @Override
    public MaintenanceAnomalyAlert save(MaintenanceAnomalyAlert alert) {
        byId.put(alert.id(), alert);
        return alert;
    }

    @Override
    public Optional<MaintenanceAnomalyAlert> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public List<MaintenanceAnomalyAlert> listByOrganization(String organizationId) {
        List<MaintenanceAnomalyAlert> result = new ArrayList<>();
        for (MaintenanceAnomalyAlert alert : byId.values()) {
            if (alert.organizationId().equals(organizationId)) {
                result.add(alert);
            }
        }
        result.sort(Comparator.comparing(MaintenanceAnomalyAlert::createdAt).thenComparing(MaintenanceAnomalyAlert::id));
        return List.copyOf(result.subList(0, Math.min(result.size(), MAX_LIST_ROWS)));
    }
}
