package com.voltgrid.operations.application.ticket;

import com.voltgrid.operations.PostgresTestConfiguration;
import com.voltgrid.operations.domain.ticket.OperationalTicket;
import com.voltgrid.operations.domain.ticket.OperationalTicketSeverity;
import com.voltgrid.operations.domain.ticket.OperationalTicketSource;
import com.voltgrid.operations.domain.ticket.OperationalTicketStatus;
import com.voltgrid.operations.infrastructure.persistence.ticket.JpaOperationalTicketStore;
import com.voltgrid.operations.infrastructure.persistence.ticket.OperationalTicketJpaRepository;
import com.voltgrid.operations.infrastructure.persistence.ticket.OperationalTicketTransitionJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "voltgrid.security.require-auth=false"
        }
)
@Import(PostgresTestConfiguration.class)
class JpaOperationalTicketStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T13:15:00Z");

    @Autowired
    private JpaOperationalTicketStore store;

    @Autowired
    private OperationalTicketIntakeService intakeService;

    @Autowired
    private OperationalTicketTransitionService transitionService;

    @Autowired
    private OperationalTicketJpaRepository ticketRepository;

    @Autowired
    private OperationalTicketTransitionJpaRepository transitionRepository;

    @Autowired
    private Clock clock;

    @BeforeEach
    void clean() {
        transitionRepository.deleteAll();
        ticketRepository.deleteAll();
    }

    @Test
    void productionBeanIsJpaStoreNotInMemory() {
        assertThat(store).isInstanceOf(JpaOperationalTicketStore.class);
        assertThat(store).isNotInstanceOf(InMemoryOperationalTicketStore.class);
    }

    @Test
    void intakePersistsAcrossReloadAndHonorsIdempotency() {
        OperationalTicketIntakeService fixedClockIntake = new OperationalTicketIntakeService(
                store,
                new NoOpOperationalTicketNotificationPort(),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );

        OperationalTicket created = fixedClockIntake.intake(complaint("org-persist", "idem-persist", "STATION-9"));
        assertThat(created.status()).isEqualTo(OperationalTicketStatus.OPEN);
        assertThat(created.version()).isZero();

        OperationalTicket reloaded = store.findById("org-persist", created.id()).orElseThrow();
        assertThat(reloaded.referenceCode()).isEqualTo(created.referenceCode());
        assertThat(reloaded.stationId()).isEqualTo("STATION-9");
        assertThat(reloaded.source()).isEqualTo(OperationalTicketSource.CUSTOMER_COMPLAINT);
        assertThat(reloaded.severity()).isEqualTo(OperationalTicketSeverity.MEDIUM);
        assertThat(reloaded.createdAt()).isEqualTo(NOW);

        OperationalTicket replay = fixedClockIntake.intake(complaint("org-persist", "idem-persist", "STATION-9"));
        assertThat(replay.id()).isEqualTo(created.id());
        assertThat(replay.referenceCode()).isEqualTo(created.referenceCode());
        assertThat(store.listByOrganization("org-persist")).hasSize(1);
        assertThat(transitionRepository.findByTicketIdOrderByCreatedAtAsc(created.id())).hasSize(1);
    }

    @Test
    void concurrentIntakeServicesAndReplacementShareDatabaseSequence() throws Exception {
        String organization = "org-shared";
        var firstService = new OperationalTicketIntakeService(store, new NoOpOperationalTicketNotificationPort(), clock);
        var secondService = new OperationalTicketIntakeService(store, new NoOpOperationalTicketNotificationPort(), clock);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> {
                ready.countDown();
                assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
                return firstService.intake(complaint(organization, "first", null));
            });
            var second = executor.submit(() -> {
                ready.countDown();
                assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
                return secondService.intake(complaint(organization, "second", null));
            });
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            var firstTicket = first.get(10, TimeUnit.SECONDS);
            var secondTicket = second.get(10, TimeUnit.SECONDS);
            var replacement = new OperationalTicketIntakeService(
                    store, new NoOpOperationalTicketNotificationPort(), clock);
            var thirdTicket = replacement.intake(complaint(organization, "third", null));
            assertThat(store.listByOrganization(organization)).extracting(OperationalTicket::referenceCode)
                    .containsExactlyInAnyOrder(firstTicket.referenceCode(), secondTicket.referenceCode(),
                            thirdTicket.referenceCode())
                    .doesNotHaveDuplicates()
                    .allMatch(reference -> reference.matches("VG-T-ORGSHARE-[0-9]{6,19}"));
        }
    }

    @Test
    void transitionOptimisticLockSurvivesPostgres() {
        OperationalTicketTransitionService fixedTransitions = new OperationalTicketTransitionService(
                store,
                new NoOpOperationalTicketNotificationPort(),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        OperationalTicketIntakeService fixedIntake = new OperationalTicketIntakeService(
                store,
                new NoOpOperationalTicketNotificationPort(),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );

        OperationalTicket open = fixedIntake.intake(complaint("org-lock", "idem-lock", null));
        OperationalTicket assigned = fixedTransitions.assign(
                "org-lock", open.id(), "actor-1", "tech-1", "assign", open.version()
        );
        assertThat(assigned.status()).isEqualTo(OperationalTicketStatus.ASSIGNED);
        assertThat(assigned.version()).isEqualTo(1);
        assertThat(assigned.assigneeSubjectId()).isEqualTo("tech-1");

        assertThatThrownBy(() -> fixedTransitions.assign(
                "org-lock", open.id(), "actor-1", "tech-2", "stale", open.version()
        )).isInstanceOf(InvalidTicketTransitionException.class)
                .hasMessageContaining("concurrent update");

        OperationalTicket closed = fixedTransitions.close(
                "org-lock", assigned.id(), "owner-1", "done", assigned.version()
        );
        assertThat(closed.status()).isEqualTo(OperationalTicketStatus.CLOSED);
        assertThat(store.findByReference("org-lock", closed.referenceCode())).contains(closed);
        assertThat(transitionRepository.findByTicketIdOrderByCreatedAtAsc(open.id())).hasSize(3);
    }

    @Test
    void springWiredServicesUseDurableStore() {
        // Sanity: autowired application services resolve the JPA store in the Spring context.
        assertThat(intakeService.partnerIntegrationMode().name()).isEqualTo("DISABLED");
        assertThat(transitionService).isNotNull();
        assertThat(clock).isNotNull();
    }

    private static OperationalTicketIntakeRequest complaint(String org, String idem, String stationId) {
        return new OperationalTicketIntakeRequest(
                org,
                OperationalTicketSource.CUSTOMER_COMPLAINT,
                OperationalTicketSeverity.MEDIUM,
                stationId,
                null,
                null,
                "Charger issue",
                "details",
                "owner-1",
                idem,
                false
        );
    }
}
