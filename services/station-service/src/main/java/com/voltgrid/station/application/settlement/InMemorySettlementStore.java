package com.voltgrid.station.application.settlement;

import com.voltgrid.station.domain.settlement.SettlementExportJob;
import com.voltgrid.station.domain.settlement.SettlementPeriodSnapshot;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaSettlementStore}.
 */
public class InMemorySettlementStore implements SettlementStore {

    private final Map<String, SettlementPeriodSnapshot> snapshots = new ConcurrentHashMap<>();
    private final Map<String, SettlementExportJob> exports = new ConcurrentHashMap<>();

    @Override
    public SettlementPeriodSnapshot saveSnapshot(SettlementPeriodSnapshot snapshot) {
        snapshots.put(snapshot.id(), snapshot);
        return snapshot;
    }

    @Override
    public Optional<SettlementPeriodSnapshot> findSnapshot(String snapshotId) {
        return Optional.ofNullable(snapshots.get(snapshotId));
    }

    @Override
    public SettlementExportJob saveExport(SettlementExportJob job) {
        exports.put(job.id(), job);
        return job;
    }

    @Override
    public Optional<SettlementExportJob> findExport(String exportId) {
        return Optional.ofNullable(exports.get(exportId));
    }
}
