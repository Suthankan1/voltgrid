package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.AllowanceLedgerOperation;
import com.voltgrid.station.domain.fleet.AllowanceRuleStatus;
import com.voltgrid.station.domain.fleet.AllowanceScopeType;
import com.voltgrid.station.domain.fleet.AllowanceSettlementMode;
import com.voltgrid.station.domain.fleet.FleetAllowanceLedgerEntry;
import com.voltgrid.station.domain.fleet.FleetAllowanceRule;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * FLT-02 corporate allowance reserve/consume/release foundation.
 * Provider settlement DISABLED; idempotent operation_ref; no overspend under concurrent reserve.
 */
@Service
public class CorporateAllowanceService {

    public static final AllowanceSettlementMode SETTLEMENT_MODE = AllowanceSettlementMode.DISABLED;

    private final AllowanceStore store;
    private final Clock clock;
    private final ConcurrentHashMap<String, Object> ruleLocks = new ConcurrentHashMap<>();

    public CorporateAllowanceService(AllowanceStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public AllowanceSettlementMode settlementMode() {
        return SETTLEMENT_MODE;
    }

    public FleetAllowanceRule createRule(
            String organizationId,
            String fleetId,
            long budgetMinor,
            Instant periodStart,
            Instant periodEnd,
            AllowanceScopeType scopeType,
            String scopeId
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(fleetId, "fleetId");
        Instant now = clock.instant();
        int version = store.listActiveRules(fleetId).stream()
                .filter(r -> r.scopeType() == scopeType)
                .filter(r -> Objects.equals(r.scopeId(), scopeId))
                .mapToInt(FleetAllowanceRule::version)
                .max()
                .orElse(0) + 1;

        // Supersede prior active versions for same scope.
        for (FleetAllowanceRule prior : store.listActiveRules(fleetId)) {
            if (prior.scopeType() == scopeType && Objects.equals(prior.scopeId(), scopeId)) {
                store.saveRule(new FleetAllowanceRule(
                        prior.id(), prior.organizationId(), prior.fleetId(), prior.version(),
                        prior.currency(), prior.periodTimezone(), prior.periodStart(), prior.periodEnd(),
                        prior.budgetMinor(), prior.scopeType(), prior.scopeId(),
                        AllowanceRuleStatus.SUPERSEDED, prior.createdAt()
                ));
            }
        }

        FleetAllowanceRule rule = new FleetAllowanceRule(
                "far_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                fleetId.trim(),
                version,
                "LKR",
                "Asia/Colombo",
                periodStart,
                periodEnd,
                budgetMinor,
                scopeType,
                scopeType == AllowanceScopeType.FLEET ? null : scopeId.trim(),
                AllowanceRuleStatus.ACTIVE,
                now
        );
        return store.saveRule(rule);
    }

    public FleetAllowanceLedgerEntry reserve(
            String ruleId,
            long amountMinor,
            String operationRef,
            String sessionRef,
            String actorId
    ) {
        return mutate(ruleId, AllowanceLedgerOperation.RESERVE, amountMinor, operationRef, sessionRef, actorId, true);
    }

    public FleetAllowanceLedgerEntry consume(
            String ruleId,
            long amountMinor,
            String operationRef,
            String sessionRef,
            String actorId
    ) {
        return mutate(ruleId, AllowanceLedgerOperation.CONSUME, amountMinor, operationRef, sessionRef, actorId, false);
    }

    public FleetAllowanceLedgerEntry release(
            String ruleId,
            long amountMinor,
            String operationRef,
            String sessionRef,
            String actorId
    ) {
        return mutate(ruleId, AllowanceLedgerOperation.RELEASE, amountMinor, operationRef, sessionRef, actorId, false);
    }

    public FleetAllowanceLedgerEntry refund(
            String ruleId,
            long amountMinor,
            String operationRef,
            String sessionRef,
            String actorId
    ) {
        if (SETTLEMENT_MODE != AllowanceSettlementMode.DISABLED) {
            throw new IllegalStateException("provider settlement must stay DISABLED");
        }
        // Local refund ledger only — no provider payout.
        return mutate(ruleId, AllowanceLedgerOperation.REFUND, amountMinor, operationRef, sessionRef, actorId, false);
    }

    public long availableMinor(String ruleId) {
        FleetAllowanceRule rule = requireActiveRule(ruleId);
        return rule.budgetMinor() - reservedOutstanding(ruleId) - consumedNet(ruleId);
    }

    private FleetAllowanceLedgerEntry mutate(
            String ruleId,
            AllowanceLedgerOperation operation,
            long amountMinor,
            String operationRef,
            String sessionRef,
            String actorId,
            boolean checkBudget
    ) {
        requireNonBlank(operationRef, "operationRef");
        requireNonBlank(actorId, "actorId");
        if (amountMinor <= 0) {
            throw new IllegalArgumentException("amountMinor must be > 0");
        }

        FleetAllowanceRule rule = requireActiveRule(ruleId);
        Optional<FleetAllowanceLedgerEntry> existing =
                store.findByOperationRef(rule.organizationId(), operationRef.trim());
        if (existing.isPresent()) {
            return existing.get();
        }

        Object lock = ruleLocks.computeIfAbsent(ruleId, id -> new Object());
        synchronized (lock) {
            existing = store.findByOperationRef(rule.organizationId(), operationRef.trim());
            if (existing.isPresent()) {
                return existing.get();
            }
            if (checkBudget) {
                long available = rule.budgetMinor() - reservedOutstanding(ruleId) - consumedNet(ruleId);
                if (amountMinor > available) {
                    throw new InsufficientAllowanceException(available, amountMinor);
                }
            }
            Instant now = clock.instant();
            if (!rule.covers(now)) {
                throw new IllegalStateException("Allowance period not active at " + now);
            }
            FleetAllowanceLedgerEntry entry = new FleetAllowanceLedgerEntry(
                    "fal_" + UUID.randomUUID().toString().replace("-", ""),
                    rule.organizationId(),
                    rule.fleetId(),
                    rule.id(),
                    operation,
                    amountMinor,
                    operationRef.trim(),
                    sessionRef,
                    actorId.trim(),
                    now
            );
            return store.append(entry);
        }
    }

    private long reservedOutstanding(String ruleId) {
        long reserved = 0;
        long released = 0;
        long consumed = 0;
        for (FleetAllowanceLedgerEntry entry : store.listLedger(ruleId)) {
            switch (entry.operation()) {
                case RESERVE -> reserved += entry.amountMinor();
                case RELEASE -> released += entry.amountMinor();
                case CONSUME -> consumed += entry.amountMinor();
                case REFUND -> {
                    // refund restores consumable capacity after consume
                }
            }
        }
        long outstandingReserve = reserved - released - consumed;
        return Math.max(0, outstandingReserve);
    }

    private long consumedNet(String ruleId) {
        long consumed = 0;
        long refunded = 0;
        for (FleetAllowanceLedgerEntry entry : store.listLedger(ruleId)) {
            switch (entry.operation()) {
                case CONSUME -> consumed += entry.amountMinor();
                case REFUND -> refunded += entry.amountMinor();
                default -> {
                }
            }
        }
        return Math.max(0, consumed - refunded);
    }

    private FleetAllowanceRule requireActiveRule(String ruleId) {
        requireNonBlank(ruleId, "ruleId");
        FleetAllowanceRule rule = store.findRule(ruleId)
                .orElseThrow(() -> new FleetAccessDeniedException("Allowance rule not found"));
        if (rule.status() != AllowanceRuleStatus.ACTIVE) {
            throw new FleetAccessDeniedException("Allowance rule not active");
        }
        return rule;
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
