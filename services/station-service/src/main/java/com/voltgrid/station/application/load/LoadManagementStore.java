package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.SiteImportLimit;
import com.voltgrid.station.domain.load.StaticLoadAllocation;

import java.util.List;
import java.util.Optional;

public interface LoadManagementStore {

    SiteImportLimit saveLimit(SiteImportLimit limit);

    Optional<SiteImportLimit> findActiveLimit(String siteId);

    StaticLoadAllocation saveAllocation(StaticLoadAllocation allocation);

    List<StaticLoadAllocation> listAllocations(String siteId, String importLimitId);
}
