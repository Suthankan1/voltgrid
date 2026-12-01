package com.voltgrid.station.application.settlement;

import com.voltgrid.station.domain.settlement.SettlementExportJob;
import com.voltgrid.station.domain.settlement.SettlementPeriodSnapshot;

import java.util.Optional;

public interface SettlementStore {

    SettlementPeriodSnapshot saveSnapshot(SettlementPeriodSnapshot snapshot);

    Optional<SettlementPeriodSnapshot> findSnapshot(String snapshotId);

    SettlementExportJob saveExport(SettlementExportJob job);

    Optional<SettlementExportJob> findExport(String exportId);
}
