package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.AllowanceRuleStatus;
import com.voltgrid.station.domain.fleet.FleetAllowanceLedgerEntry;
import com.voltgrid.station.domain.fleet.FleetAllowanceRule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaAllowanceStore}.
 */
public class InMemoryAllowanceStore implements AllowanceStore {

    private final Map<String, FleetAllowanceRule> rules = new ConcurrentHashMap<>();
    private final Map<String, FleetAllowanceLedgerEntry> ledgerById = new ConcurrentHashMap<>();
    private final Map<String, String> opRefIndex = new ConcurrentHashMap<>();

    @Override
    public FleetAllowanceRule saveRule(FleetAllowanceRule rule) {
        rules.put(rule.id(), rule);
        return rule;
    }

    @Override
    public Optional<FleetAllowanceRule> findRule(String ruleId) {
        return Optional.ofNullable(rules.get(ruleId));
    }

    @Override
    public List<FleetAllowanceRule> listActiveRules(String fleetId) {
        List<FleetAllowanceRule> result = new ArrayList<>();
        for (FleetAllowanceRule rule : rules.values()) {
            if (rule.fleetId().equals(fleetId) && rule.status() == AllowanceRuleStatus.ACTIVE) {
                result.add(rule);
            }
        }
        result.sort(Comparator.comparingInt(FleetAllowanceRule::version).reversed());
        return result;
    }

    @Override
    public Optional<FleetAllowanceLedgerEntry> findByOperationRef(String organizationId, String operationRef) {
        String id = opRefIndex.get(organizationId + "|" + operationRef);
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(ledgerById.get(id));
    }

    @Override
    public synchronized FleetAllowanceLedgerEntry append(FleetAllowanceLedgerEntry entry) {
        String key = entry.organizationId() + "|" + entry.operationRef();
        if (opRefIndex.containsKey(key)) {
            throw new IllegalStateException("duplicate operation_ref");
        }
        opRefIndex.put(key, entry.id());
        ledgerById.put(entry.id(), entry);
        return entry;
    }

    @Override
    public List<FleetAllowanceLedgerEntry> listLedger(String ruleId) {
        List<FleetAllowanceLedgerEntry> result = new ArrayList<>();
        for (FleetAllowanceLedgerEntry entry : ledgerById.values()) {
            if (entry.ruleId().equals(ruleId)) {
                result.add(entry);
            }
        }
        result.sort(Comparator.comparing(FleetAllowanceLedgerEntry::createdAt));
        return result;
    }
}
