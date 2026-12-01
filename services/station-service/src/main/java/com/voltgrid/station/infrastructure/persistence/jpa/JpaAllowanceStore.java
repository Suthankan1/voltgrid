package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.fleet.AllowanceStore;
import com.voltgrid.station.domain.fleet.AllowanceLedgerOperation;
import com.voltgrid.station.domain.fleet.AllowanceRuleStatus;
import com.voltgrid.station.domain.fleet.AllowanceScopeType;
import com.voltgrid.station.domain.fleet.FleetAllowanceLedgerEntry;
import com.voltgrid.station.domain.fleet.FleetAllowanceRule;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable FLT-02 allowance store on Flyway V38.
 * Provider settlement remains {@code AllowanceSettlementMode.DISABLED}.
 */
@Component
public class JpaAllowanceStore implements AllowanceStore {

    private final FleetAllowanceRuleJpaRepository ruleRepository;
    private final FleetAllowanceLedgerJpaRepository ledgerRepository;

    public JpaAllowanceStore(
            FleetAllowanceRuleJpaRepository ruleRepository,
            FleetAllowanceLedgerJpaRepository ledgerRepository
    ) {
        this.ruleRepository = ruleRepository;
        this.ledgerRepository = ledgerRepository;
    }

    @Override
    @Transactional
    public FleetAllowanceRule saveRule(FleetAllowanceRule rule) {
        Optional<FleetAllowanceRuleEntity> existing = ruleRepository.findById(rule.id());
        if (existing.isPresent()) {
            FleetAllowanceRuleEntity entity = existing.get();
            entity.replaceMutableState(
                    rule.periodStart(),
                    rule.periodEnd(),
                    rule.budgetMinor(),
                    rule.status().name()
            );
            return toRule(ruleRepository.saveAndFlush(entity));
        }
        return toRule(ruleRepository.saveAndFlush(fromRule(rule)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FleetAllowanceRule> findRule(String ruleId) {
        return ruleRepository.findById(ruleId).map(JpaAllowanceStore::toRule);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FleetAllowanceRule> listActiveRules(String fleetId) {
        return ruleRepository.findByFleetIdAndStatusOrderByVersionDesc(fleetId, AllowanceRuleStatus.ACTIVE.name())
                .stream()
                .map(JpaAllowanceStore::toRule)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FleetAllowanceLedgerEntry> findByOperationRef(String organizationId, String operationRef) {
        return ledgerRepository.findByOrganizationIdAndOperationRef(organizationId, operationRef)
                .map(JpaAllowanceStore::toLedger);
    }

    @Override
    @Transactional
    public FleetAllowanceLedgerEntry append(FleetAllowanceLedgerEntry entry) {
        try {
            return toLedger(ledgerRepository.saveAndFlush(fromLedger(entry)));
        } catch (DataIntegrityViolationException conflict) {
            throw new IllegalStateException("duplicate operation_ref", conflict);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<FleetAllowanceLedgerEntry> listLedger(String ruleId) {
        return ledgerRepository.findByRuleIdOrderByCreatedAtAsc(ruleId).stream()
                .map(JpaAllowanceStore::toLedger)
                .toList();
    }

    private static FleetAllowanceRule toRule(FleetAllowanceRuleEntity entity) {
        return new FleetAllowanceRule(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getFleetId(),
                entity.getVersion(),
                entity.getCurrency(),
                entity.getPeriodTimezone(),
                entity.getPeriodStart(),
                entity.getPeriodEnd(),
                entity.getBudgetMinor(),
                AllowanceScopeType.valueOf(entity.getScopeType()),
                entity.getScopeId(),
                AllowanceRuleStatus.valueOf(entity.getStatus()),
                entity.getCreatedAt()
        );
    }

    private static FleetAllowanceRuleEntity fromRule(FleetAllowanceRule rule) {
        return new FleetAllowanceRuleEntity(
                rule.id(),
                rule.organizationId(),
                rule.fleetId(),
                rule.version(),
                rule.currency(),
                rule.periodTimezone(),
                rule.periodStart(),
                rule.periodEnd(),
                rule.budgetMinor(),
                rule.scopeType().name(),
                rule.scopeId(),
                rule.status().name(),
                rule.createdAt()
        );
    }

    private static FleetAllowanceLedgerEntry toLedger(FleetAllowanceLedgerEntryEntity entity) {
        return new FleetAllowanceLedgerEntry(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getFleetId(),
                entity.getRuleId(),
                AllowanceLedgerOperation.valueOf(entity.getOperation()),
                entity.getAmountMinor(),
                entity.getOperationRef(),
                entity.getSessionRef(),
                entity.getActorId(),
                entity.getCreatedAt()
        );
    }

    private static FleetAllowanceLedgerEntryEntity fromLedger(FleetAllowanceLedgerEntry entry) {
        return new FleetAllowanceLedgerEntryEntity(
                entry.id(),
                entry.organizationId(),
                entry.fleetId(),
                entry.ruleId(),
                entry.operation().name(),
                entry.amountMinor(),
                entry.operationRef(),
                entry.sessionRef(),
                entry.actorId(),
                entry.createdAt()
        );
    }
}
