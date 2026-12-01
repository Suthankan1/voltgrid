package com.voltgrid.station.messaging.outbox;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        properties = {
                "voltgrid.kafka.outbox.relay-enabled=false"
        }
)
@Testcontainers
class OutboxSameAggregateOrderingIntegrationTests {

    private static final String STATION_A =
            "STATION-A-ORDERING";

    private static final String STATION_B =
            "STATION-B-ORDERING";

    @Container
    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer(
                    "postgres:18.6"
            )
                    .withDatabaseName(
                            "voltgrid_station"
                    )
                    .withUsername(
                            "voltgrid"
                    )
                    .withPassword(
                            "voltgrid_dev"
                    );

    @DynamicPropertySource
    static void configurePostgres(
            DynamicPropertyRegistry registry
    ) {
        registry.add(
                "spring.datasource.url",
                POSTGRES::getJdbcUrl
        );

        registry.add(
                "spring.datasource.username",
                POSTGRES::getUsername
        );

        registry.add(
                "spring.datasource.password",
                POSTGRES::getPassword
        );
    }

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void cleanDatabase() {
        outboxEventRepository.deleteAll();
    }

    @Test
    void shouldNotClaimLaterSameAggregateEventWhileEarlierSiblingIsLocked()
            throws Exception {

        var eventOneId =
                UUID.fromString(
                        "00000000-0000-4000-8000-000000000041"
                );

        var eventTwoId =
                UUID.fromString(
                        "00000000-0000-4000-8000-000000000042"
                );

        var eventThreeId =
                UUID.fromString(
                        "00000000-0000-4000-8000-000000000043"
                );

        /*
         * E1 / E2 share Station A (seq 41 then 42).
         * E3 belongs to Station B and must remain
         * eligible while E1 is locked by another relay.
         *
         * Naive SKIP LOCKED ordered only by created_at
         * would incorrectly claim E2 next.
         */
        saveEvent(
                eventOneId,
                STATION_A,
                Instant.parse(
                        "2026-12-01T09:00:00Z"
                )
        );

        saveEvent(
                eventTwoId,
                STATION_A,
                Instant.parse(
                        "2026-12-01T09:00:01Z"
                )
        );

        saveEvent(
                eventThreeId,
                STATION_B,
                Instant.parse(
                        "2026-12-01T09:00:02Z"
                )
        );

        var firstRowClaimed =
                new CountDownLatch(1);

        var releaseFirstTransaction =
                new CountDownLatch(1);

        var executor =
                Executors.newFixedThreadPool(
                        2
                );

        try {
            var firstClaim =
                    executor.submit(
                            () ->
                                    claimFirstAndHoldLock(
                                            firstRowClaimed,
                                            releaseFirstTransaction
                                    )
                    );

            assertTrue(
                    firstRowClaimed.await(
                            5,
                            TimeUnit.SECONDS
                    ),
                    "First transaction did not claim an outbox row"
            );

            var secondClaim =
                    executor.submit(
                            this::claimNext
                    );

            var secondClaimedId =
                    secondClaim.get(
                            5,
                            TimeUnit.SECONDS
                    );

            releaseFirstTransaction.countDown();

            var firstClaimedId =
                    firstClaim.get(
                            5,
                            TimeUnit.SECONDS
                    );

            assertThat(
                    firstClaimedId
            ).isEqualTo(
                    eventOneId
            );

            assertThat(
                    secondClaimedId
            )
                    .as(
                            "While E1 is locked, the peer relay must claim E3 (other aggregate), not E2"
                    )
                    .isEqualTo(
                            eventThreeId
                    );

            markPublished(
                    eventOneId
            );

            var thirdClaimedId =
                    claimNext();

            assertThat(
                    thirdClaimedId
            )
                    .as(
                            "After E1 is published, the next claim must be E2 for Station A"
                    )
                    .isEqualTo(
                            eventTwoId
                    );

        } finally {
            releaseFirstTransaction.countDown();

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            5,
                            TimeUnit.SECONDS
                    )
            );
        }
    }

    @Test
    void shouldBlockSameAggregateSuccessorWhileEarlierHeadIsQuarantined() {
        var eventOneId =
                UUID.fromString(
                        "00000000-0000-4000-8000-000000000051"
                );

        var eventTwoId =
                UUID.fromString(
                        "00000000-0000-4000-8000-000000000052"
                );

        var eventThreeId =
                UUID.fromString(
                        "00000000-0000-4000-8000-000000000053"
                );

        saveEvent(
                eventOneId,
                STATION_A,
                Instant.parse(
                        "2026-12-01T10:00:00Z"
                )
        );

        saveEvent(
                eventTwoId,
                STATION_A,
                Instant.parse(
                        "2026-12-01T10:00:01Z"
                )
        );

        saveEvent(
                eventThreeId,
                STATION_B,
                Instant.parse(
                        "2026-12-01T10:00:02Z"
                )
        );

        quarantine(
                eventOneId
        );

        /*
         * Quarantined E1 is not itself claimable, but must still
         * fence E2. Station B's E3 remains eligible so other
         * aggregates are not globally head-of-line blocked.
         */
        assertThat(
                claimNext()
        ).isEqualTo(
                eventThreeId
        );

        markPublished(
                eventThreeId
        );

        var transaction =
                new TransactionTemplate(
                        transactionManager
                );

        var blocked =
                transaction.execute(
                        status ->
                                outboxEventRepository
                                        .findNextUnpublishedForUpdate()
                );

        assertThat(
                blocked
        )
                .as(
                        "E2 must not be claimable while earlier unpublished quarantined E1 exists for the same aggregate"
                )
                .isEmpty();

        transaction.executeWithoutResult(
                status ->
                        outboxEventRepository
                                .resetQuarantinedEvents()
        );

        assertThat(
                claimNext()
        ).isEqualTo(
                eventOneId
        );
    }

    private UUID claimFirstAndHoldLock(
            CountDownLatch firstRowClaimed,
            CountDownLatch releaseFirstTransaction
    ) {
        var transaction =
                new TransactionTemplate(
                        transactionManager
                );

        return transaction.execute(
                status -> {
                    var event =
                            outboxEventRepository
                                    .findNextUnpublishedForUpdate()
                                    .orElseThrow();

                    firstRowClaimed.countDown();

                    try {
                        if (!releaseFirstTransaction.await(
                                10,
                                TimeUnit.SECONDS
                        )) {
                            throw new IllegalStateException(
                                    "Timed out waiting to release first transaction"
                            );
                        }

                    } catch (InterruptedException exception) {
                        Thread.currentThread()
                                .interrupt();

                        throw new IllegalStateException(
                                "Interrupted while holding outbox row lock",
                                exception
                        );
                    }

                    return event.getId();
                }
        );
    }

    private UUID claimNext() {
        var transaction =
                new TransactionTemplate(
                        transactionManager
                );

        return transaction.execute(
                status ->
                        outboxEventRepository
                                .findNextUnpublishedForUpdate()
                                .orElseThrow()
                                .getId()
        );
    }

    private void quarantine(
            UUID eventId
    ) {
        var transaction =
                new TransactionTemplate(
                        transactionManager
                );

        transaction.executeWithoutResult(
                status -> {
                    var event =
                            outboxEventRepository
                                    .findById(
                                            eventId
                                    )
                                    .orElseThrow();

                    for (var attempt = 0; attempt < 5; attempt++) {
                        event.recordFailure(
                                "quarantine-for-ordering-test",
                                Instant.parse(
                                        "2026-12-01T10:30:00Z"
                                )
                        );
                    }

                    outboxEventRepository.saveAndFlush(
                            event
                    );
                }
        );
    }

    private void markPublished(
            UUID eventId
    ) {
        var transaction =
                new TransactionTemplate(
                        transactionManager
                );

        transaction.executeWithoutResult(
                status -> {
                    var event =
                            outboxEventRepository
                                    .findById(
                                            eventId
                                    )
                                    .orElseThrow();

                    event.markPublished(
                            Instant.parse(
                                    "2026-12-01T11:00:00Z"
                            )
                    );

                    outboxEventRepository.saveAndFlush(
                            event
                    );
                }
        );
    }

    private void saveEvent(
            UUID eventId,
            String stationId,
            Instant createdAt
    ) {
        outboxEventRepository.saveAndFlush(
                new OutboxEventEntity(
                        eventId,
                        "ChargingStation",
                        stationId,
                        "StationStatusChanged",
                        """
                        {
                          "eventId": "%s",
                          "stationId": "%s",
                          "previousStatus": "OFFLINE",
                          "currentStatus": "ONLINE"
                        }
                        """
                                .formatted(
                                        eventId,
                                        stationId
                                ),
                        createdAt,
                        createdAt
                )
        );
    }
}
