package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.AllowanceScopeType;
import com.voltgrid.station.domain.fleet.AllowanceSettlementMode;
import com.voltgrid.station.infrastructure.persistence.jpa.FleetAllowanceLedgerJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.FleetAllowanceRuleJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaAllowanceStore;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "voltgrid.security.require-auth=false",
                "voltgrid.ocpp.auth-required=false",
                "voltgrid.ocpp.require-secure-transport=false",
                "management.otlp.metrics.export.enabled=false"
        }
)
@Import(PostgresTestConfiguration.class)
class JpaAllowanceStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T16:00:00Z");
    private static final String ORG = "org_voltgrid_default";
    private static final String FLEET = "flt_allowance_it";

    @Autowired
    private JpaAllowanceStore store;

    @Autowired
    private FleetAllowanceRuleJpaRepository ruleRepository;

    @Autowired
    private FleetAllowanceLedgerJpaRepository ledgerRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clean() {
        ledgerRepository.deleteAll();
        ruleRepository.deleteAll();
        jdbcTemplate.update("DELETE FROM fleets WHERE id = ?", FLEET);
        jdbcTemplate.update(
                """
                INSERT INTO fleets (id, organization_id, name, status, created_at, updated_at)
                VALUES (?, ?, 'Allowance IT Fleet', 'ACTIVE', NOW(), NOW())
                """,
                FLEET,
                ORG
        );
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaAllowanceStore.class);
        assertThat(store).isNotInstanceOf(InMemoryAllowanceStore.class);
    }

    @Test
    void reserveIsIdempotentAndSurvivesReloadWithSettlementDisabled() {
        CorporateAllowanceService service = new CorporateAllowanceService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.settlementMode()).isEqualTo(AllowanceSettlementMode.DISABLED);

        var rule = service.createRule(
                ORG,
                FLEET,
                10_000,
                NOW.minusSeconds(60),
                NOW.plusSeconds(86_400),
                AllowanceScopeType.FLEET,
                null
        );

        var first = service.reserve(rule.id(), 4_000, "op-jpa-reserve-1", "sess-1", "actor");
        var replay = service.reserve(rule.id(), 4_000, "op-jpa-reserve-1", "sess-1", "actor");
        assertThat(replay.id()).isEqualTo(first.id());
        assertThat(service.availableMinor(rule.id())).isEqualTo(6_000);

        assertThat(store.findByOperationRef(ORG, "op-jpa-reserve-1")).isPresent();
        assertThat(store.listLedger(rule.id())).hasSize(1);
        assertThat(store.findRule(rule.id()).orElseThrow().budgetMinor()).isEqualTo(10_000);
    }
}
