package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.AllowanceScopeType;
import com.voltgrid.station.domain.fleet.AllowanceSettlementMode;
import com.voltgrid.station.domain.fleet.FleetAllowanceLedgerEntry;
import com.voltgrid.station.domain.fleet.FleetAllowanceRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CorporateAllowanceServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T07:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private CorporateAllowanceService allowances;

    @BeforeEach
    void setUp() {
        allowances = new CorporateAllowanceService(new InMemoryAllowanceStore(), CLOCK);
    }

    @Test
    void settlementStaysDisabledAndIdempotentReserveDoesNotDoubleSpend() {
        assertThat(allowances.settlementMode()).isEqualTo(AllowanceSettlementMode.DISABLED);
        FleetAllowanceRule rule = allowances.createRule(
                "org-a", "flt-1", 10_000,
                NOW.minusSeconds(60), NOW.plusSeconds(86_400),
                AllowanceScopeType.FLEET, null
        );

        FleetAllowanceLedgerEntry first = allowances.reserve(rule.id(), 4_000, "op-reserve-1", "sess-1", "actor");
        FleetAllowanceLedgerEntry replay = allowances.reserve(rule.id(), 4_000, "op-reserve-1", "sess-1", "actor");
        assertThat(replay.id()).isEqualTo(first.id());
        assertThat(allowances.availableMinor(rule.id())).isEqualTo(6_000);
    }

    @Test
    void concurrentReservesCannotOverspendBudget() throws Exception {
        FleetAllowanceRule rule = allowances.createRule(
                "org-a", "flt-1", 5_000,
                NOW.minusSeconds(60), NOW.plusSeconds(86_400),
                AllowanceScopeType.DRIVER, "driver-1"
        );

        ExecutorService pool = Executors.newFixedThreadPool(8);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger insufficient = new AtomicInteger();
        List<Callable<Void>> tasks = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            int idx = i;
            tasks.add(() -> {
                try {
                    allowances.reserve(rule.id(), 2_000, "op-conc-" + idx, "sess-" + idx, "actor");
                    success.incrementAndGet();
                } catch (InsufficientAllowanceException ex) {
                    insufficient.incrementAndGet();
                }
                return null;
            });
        }
        List<Future<Void>> futures = pool.invokeAll(tasks);
        for (Future<Void> future : futures) {
            future.get();
        }
        pool.shutdownNow();

        assertThat(success.get()).isEqualTo(2);
        assertThat(insufficient.get()).isEqualTo(6);
        assertThat(allowances.availableMinor(rule.id())).isEqualTo(1_000);
    }

    @Test
    void releaseConsumeRefundFlowKeepsBudgetConsistent() {
        FleetAllowanceRule rule = allowances.createRule(
                "org-a", "flt-1", 10_000,
                NOW.minusSeconds(60), NOW.plusSeconds(86_400),
                AllowanceScopeType.VEHICLE, "veh-1"
        );
        allowances.reserve(rule.id(), 3_000, "op-r1", "sess-1", "actor");
        allowances.release(rule.id(), 3_000, "op-rel1", "sess-1", "actor");
        assertThat(allowances.availableMinor(rule.id())).isEqualTo(10_000);

        allowances.reserve(rule.id(), 4_000, "op-r2", "sess-2", "actor");
        allowances.consume(rule.id(), 3_500, "op-c2", "sess-2", "actor");
        // 500 remains reserved until released; available = 10000 - 500 - 3500
        assertThat(allowances.availableMinor(rule.id())).isEqualTo(6_000);
        allowances.release(rule.id(), 500, "op-rel2", "sess-2", "actor");
        assertThat(allowances.availableMinor(rule.id())).isEqualTo(6_500);

        allowances.refund(rule.id(), 500, "op-rf2", "sess-2", "actor");
        assertThat(allowances.availableMinor(rule.id())).isEqualTo(7_000);

        assertThatThrownBy(() -> allowances.reserve(rule.id(), 8_000, "op-over", "sess-3", "actor"))
                .isInstanceOf(InsufficientAllowanceException.class);
    }
}
