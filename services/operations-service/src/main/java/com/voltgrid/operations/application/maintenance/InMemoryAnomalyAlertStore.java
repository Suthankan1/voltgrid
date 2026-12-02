package com.voltgrid.operations.application.maintenance;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.domain.maintenance.MaintenanceAnomalyAlert;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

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
    public List<MaintenanceAnomalyAlert> listPage(String organizationId, CollectionPosition after, int limit) {
        return byId.values().stream()
                .filter(alert -> alert.organizationId().equals(organizationId))
                .filter(alert -> after == null || after.isFollowedByAscendingTime(alert.createdAt(), alert.id()))
                .sorted(Comparator.comparing(MaintenanceAnomalyAlert::createdAt).thenComparing(MaintenanceAnomalyAlert::id))
                .limit(limit)
                .toList();
    }
}
