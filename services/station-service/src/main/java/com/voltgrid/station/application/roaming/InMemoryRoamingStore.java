package com.voltgrid.station.application.roaming;

import com.voltgrid.station.domain.roaming.RoamingCdrReconcileRecord;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Unit-test double; production uses {@code JpaRoamingStore}. */
public class InMemoryRoamingStore implements RoamingStore {

    private final Map<String, RoamingCdrReconcileRecord> byId = new ConcurrentHashMap<>();

    @Override
    public RoamingCdrReconcileRecord save(RoamingCdrReconcileRecord record) {
        byId.put(record.id(), record);
        return record;
    }

    @Override
    public Optional<RoamingCdrReconcileRecord> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public List<RoamingCdrReconcileRecord> listByOrganization(String organizationId) {
        List<RoamingCdrReconcileRecord> result = new ArrayList<>();
        for (RoamingCdrReconcileRecord record : byId.values()) {
            if (record.organizationId().equals(organizationId)) {
                result.add(record);
            }
        }
        result.sort(Comparator.comparing(RoamingCdrReconcileRecord::createdAt));
        return result;
    }
}
