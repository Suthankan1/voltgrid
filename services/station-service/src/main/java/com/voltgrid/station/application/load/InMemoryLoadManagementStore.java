package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.SiteImportLimit;
import com.voltgrid.station.domain.load.StaticLoadAllocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Unit-test double; production uses {@code JpaLoadManagementStore}. */
public class InMemoryLoadManagementStore implements LoadManagementStore {

    private final Map<String, SiteImportLimit> limits = new ConcurrentHashMap<>();
    private final Map<String, StaticLoadAllocation> allocations = new ConcurrentHashMap<>();

    @Override
    public SiteImportLimit saveLimit(SiteImportLimit limit) {
        limits.put(limit.id(), limit);
        return limit;
    }

    @Override
    public Optional<SiteImportLimit> findActiveLimit(String siteId) {
        return limits.values().stream()
                .filter(l -> l.siteId().equals(siteId) && "ACTIVE".equals(l.status()))
                .max(Comparator.comparingInt(SiteImportLimit::version));
    }

    @Override
    public StaticLoadAllocation saveAllocation(StaticLoadAllocation allocation) {
        allocations.put(allocation.id(), allocation);
        return allocation;
    }

    @Override
    public List<StaticLoadAllocation> listAllocations(String siteId, String importLimitId) {
        List<StaticLoadAllocation> result = new ArrayList<>();
        for (StaticLoadAllocation allocation : allocations.values()) {
            if (allocation.siteId().equals(siteId) && allocation.importLimitId().equals(importLimitId)) {
                result.add(allocation);
            }
        }
        return result;
    }
}
