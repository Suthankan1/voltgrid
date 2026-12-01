package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.SiteSolarBessSnapshot;
import com.voltgrid.station.domain.load.SolarBessOptimizationPlan;
import com.voltgrid.station.domain.load.SolarBessPlanStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Unit-test double; production uses {@code JpaSolarBessStore}. */
public class InMemorySolarBessStore implements SolarBessStore {

    private final Map<String, SiteSolarBessSnapshot> snapshots = new ConcurrentHashMap<>();
    private final Map<String, SolarBessOptimizationPlan> plans = new ConcurrentHashMap<>();

    @Override
    public SiteSolarBessSnapshot saveSnapshot(SiteSolarBessSnapshot snapshot) {
        snapshots.put(snapshot.id(), snapshot);
        return snapshot;
    }

    @Override
    public Optional<SiteSolarBessSnapshot> findSnapshot(String id) {
        return Optional.ofNullable(snapshots.get(id));
    }

    @Override
    public Optional<SiteSolarBessSnapshot> findLatestSnapshot(String siteId) {
        return snapshots.values().stream()
                .filter(s -> s.siteId().equals(siteId))
                .max(Comparator.comparing(SiteSolarBessSnapshot::observedAt)
                        .thenComparing(SiteSolarBessSnapshot::createdAt));
    }

    @Override
    public SolarBessOptimizationPlan savePlan(SolarBessOptimizationPlan plan) {
        plans.put(plan.id(), plan);
        return plan;
    }

    @Override
    public Optional<SolarBessOptimizationPlan> findPlan(String id) {
        return Optional.ofNullable(plans.get(id));
    }

    @Override
    public List<SolarBessOptimizationPlan> listActivePlans(String siteId) {
        List<SolarBessOptimizationPlan> result = new ArrayList<>();
        for (SolarBessOptimizationPlan plan : plans.values()) {
            if (plan.siteId().equals(siteId)
                    && (plan.status() == SolarBessPlanStatus.OPTIMIZED_SHADOW
                    || plan.status() == SolarBessPlanStatus.SAFE_FALLBACK
                    || plan.status() == SolarBessPlanStatus.DRAFT)) {
                result.add(plan);
            }
        }
        result.sort(Comparator.comparing(SolarBessOptimizationPlan::createdAt));
        return result;
    }
}
