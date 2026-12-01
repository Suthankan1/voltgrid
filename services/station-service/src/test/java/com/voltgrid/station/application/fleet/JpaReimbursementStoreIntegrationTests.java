package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.ReimbursementChargingType;
import com.voltgrid.station.domain.fleet.ReimbursementClaimStatus;
import com.voltgrid.station.domain.fleet.ReimbursementPayoutMode;
import com.voltgrid.station.infrastructure.persistence.jpa.FleetReimbursementClaimJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.FleetReimbursementPolicyJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaReimbursementStore;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
class JpaReimbursementStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T16:15:00Z");
    private static final String ORG = "org_voltgrid_default";
    private static final String FLEET = "flt_reimb_it";

    @Autowired
    private JpaReimbursementStore store;

    @Autowired
    private FleetReimbursementPolicyJpaRepository policyRepository;

    @Autowired
    private FleetReimbursementClaimJpaRepository claimRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clean() {
        claimRepository.deleteAll();
        policyRepository.deleteAll();
        jdbcTemplate.update("DELETE FROM fleets WHERE id = ?", FLEET);
        jdbcTemplate.update(
                """
                INSERT INTO fleets (id, organization_id, name, status, created_at, updated_at)
                VALUES (?, ?, 'Reimbursement IT Fleet', 'ACTIVE', NOW(), NOW())
                """,
                FLEET,
                ORG
        );
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaReimbursementStore.class);
        assertThat(store).isNotInstanceOf(InMemoryReimbursementStore.class);
    }

    @Test
    void submitAndDuplicateSurviveReloadWithPayoutDisabled() {
        ReimbursementService service = new ReimbursementService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.payoutMode()).isEqualTo(ReimbursementPayoutMode.DISABLED);

        service.publishPolicy(ORG, FLEET, ReimbursementChargingType.HOME, "LKR", 2500, NOW.minusSeconds(60));

        var claim = service.submitClaim(
                ORG,
                FLEET,
                "driver-1",
                "veh-1",
                ReimbursementChargingType.HOME,
                "evd-jpa-1",
                "sess-1",
                10_000
        );
        assertThat(claim.status()).isEqualTo(ReimbursementClaimStatus.SUBMITTED);
        assertThat(store.findClaimByEvidence(ORG, "evd-jpa-1")).isPresent();

        assertThatThrownBy(() -> service.submitClaim(
                ORG,
                FLEET,
                "driver-1",
                "veh-1",
                ReimbursementChargingType.HOME,
                "evd-jpa-1",
                "sess-2",
                5_000
        )).isInstanceOf(DuplicateReimbursementException.class);

        assertThatThrownBy(() -> service.payout(claim.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
