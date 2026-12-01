package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.FleetAllowanceLedgerEntry;
import com.voltgrid.station.domain.fleet.FleetAllowanceRule;

import java.util.List;
import java.util.Optional;

public interface AllowanceStore {

    FleetAllowanceRule saveRule(FleetAllowanceRule rule);

    Optional<FleetAllowanceRule> findRule(String ruleId);

    List<FleetAllowanceRule> listActiveRules(String fleetId);

    Optional<FleetAllowanceLedgerEntry> findByOperationRef(String organizationId, String operationRef);

    FleetAllowanceLedgerEntry append(FleetAllowanceLedgerEntry entry);

    List<FleetAllowanceLedgerEntry> listLedger(String ruleId);
}
