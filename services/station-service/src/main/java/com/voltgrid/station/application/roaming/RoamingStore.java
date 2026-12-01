package com.voltgrid.station.application.roaming;

import com.voltgrid.station.domain.roaming.RoamingCdrReconcileRecord;

import java.util.List;
import java.util.Optional;

public interface RoamingStore {

    RoamingCdrReconcileRecord save(RoamingCdrReconcileRecord record);

    Optional<RoamingCdrReconcileRecord> findById(String id);

    List<RoamingCdrReconcileRecord> listByOrganization(String organizationId);
}
