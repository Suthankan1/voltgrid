package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.SiteSolarBessSnapshot;
import com.voltgrid.station.domain.load.SolarBessOptimizationPlan;

import java.util.List;
import java.util.Optional;

public interface SolarBessStore {

    SiteSolarBessSnapshot saveSnapshot(SiteSolarBessSnapshot snapshot);

    Optional<SiteSolarBessSnapshot> findSnapshot(String id);

    Optional<SiteSolarBessSnapshot> findLatestSnapshot(String siteId);

    SolarBessOptimizationPlan savePlan(SolarBessOptimizationPlan plan);

    Optional<SolarBessOptimizationPlan> findPlan(String id);

    List<SolarBessOptimizationPlan> listActivePlans(String siteId);
}
