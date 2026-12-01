package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.FleetFinanceViewMode;
import com.voltgrid.station.infrastructure.persistence.jpa.FleetAllowanceLedgerJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.FleetAllowanceRuleJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.FleetJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.FleetReimbursementClaimJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.FleetReimbursementPolicyJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.FleetVehicleAssignmentJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaFleetStore;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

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
class JpaFleetStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T15:45:00Z");
    private static final String ORG = "org_voltgrid_default";

    @Autowired
    private JpaFleetStore store;

    @Autowired
    private FleetJpaRepository fleetRepository;

    @Autowired
    private FleetVehicleAssignmentJpaRepository assignmentRepository;

    @Autowired
    private FleetReimbursementClaimJpaRepository reimbursementClaimRepository;

    @Autowired
    private FleetReimbursementPolicyJpaRepository reimbursementPolicyRepository;

    @Autowired
    private FleetAllowanceLedgerJpaRepository allowanceLedgerRepository;

    @Autowired
    private FleetAllowanceRuleJpaRepository allowanceRuleRepository;

    @BeforeEach
    void clean() {
        // Shared SpringBootTest context keeps one Postgres; clear FLT-02/03 children first.
        reimbursementClaimRepository.deleteAll();
        reimbursementPolicyRepository.deleteAll();
        allowanceLedgerRepository.deleteAll();
        allowanceRuleRepository.deleteAll();
        assignmentRepository.deleteAll();
        fleetRepository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaFleetStore.class);
        assertThat(store).isNotInstanceOf(InMemoryFleetStore.class);
    }

    @Test
    void createAssignReassignSurviveReloadWithFinanceDisabled() {
        FleetPortalService portal = new FleetPortalService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(portal.financeViewMode()).isEqualTo(FleetFinanceViewMode.DISABLED);

        var fleet = portal.createFleet(ORG, "North Depot Fleet");
        var first = portal.assignVehicle(ORG, fleet.id(), "veh-jpa-1", "driver-1", null);
        assertThat(first.effectiveTo()).isNull();

        var reassigned = portal.assignVehicle(ORG, fleet.id(), "veh-jpa-1", "driver-2", null);
        assertThat(reassigned.driverSubjectId()).isEqualTo("driver-2");

        var history = store.listAssignments(fleet.id());
        assertThat(history).hasSize(2);
        assertThat(store.findFleet(fleet.id()).orElseThrow().name()).isEqualTo("North Depot Fleet");
        assertThat(store.findActiveAssignment(fleet.id(), "veh-jpa-1", NOW)).isPresent();
        assertThat(store.findActiveAssignment(fleet.id(), "veh-jpa-1", NOW).orElseThrow().driverSubjectId())
                .isEqualTo("driver-2");

        var closed = history.stream().filter(a -> a.id().equals(first.id())).findFirst().orElseThrow();
        assertThat(closed.effectiveTo()).isEqualTo(NOW);

        assertThatThrownBy(() -> portal.requireFleetInOrg("org-other", fleet.id()))
                .isInstanceOf(FleetAccessDeniedException.class);
    }
}
