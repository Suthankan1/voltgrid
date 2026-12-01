package com.voltgrid.operations.application;

import com.voltgrid.operations.PostgresTestConfiguration;
import com.voltgrid.operations.messaging.event.StationStatusChangedEvent;
import com.voltgrid.operations.messaging.idempotency.ProcessedEventReceiptRepository;
import com.voltgrid.operations.projection.station.StationStatusProjectionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        properties = {
                "spring.kafka.listener.auto-startup=false"
        }
)
@Import(PostgresTestConfiguration.class)
class ProjectingStationStatusChangedHandlerIntegrationTests {

    @Autowired
    private ProjectingStationStatusChangedHandler handler;

    @Autowired
    private StationStatusProjectionRepository repository;

    @Autowired
    private ProcessedEventReceiptRepository receiptRepository;

    @BeforeEach
    void cleanDatabase() {
        receiptRepository.deleteAll();
        repository.deleteAll();
    }

    @Test
    void shouldCreateProjectionForFirstStationEvent() {
        var eventId =
                UUID.randomUUID();

        handler.handle(
                new StationStatusChangedEvent(
                        eventId,
                        "STATION-001",
                        "OFFLINE",
                        "ONLINE",
                        Instant.parse(
                                "2026-09-14T03:00:00Z"
                        )
                )
        );

        var projection =
                repository
                        .findById(
                                "STATION-001"
                        )
                        .orElseThrow();

        assertThat(
                projection.getCurrentStatus()
        ).isEqualTo(
                "ONLINE"
        );

        assertThat(
                projection.getLastEventId()
        ).isEqualTo(
                eventId
        );

        assertThat(
                projection.getStatusChangedAt()
        ).isEqualTo(
                Instant.parse(
                        "2026-09-14T03:00:00Z"
                )
        );

        assertThat(
                projection.getUpdatedAt()
        ).isNotNull();

        var receipt =
                receiptRepository
                        .findById(
                                eventId
                        )
                        .orElseThrow();

        assertThat(
                receipt.getEventType()
        ).isEqualTo(
                "StationStatusChanged"
        );

        assertThat(
                receipt.getProcessedAt()
        ).isNotNull();
    }

    @Test
    void shouldUpdateProjectionWhenNewerEventArrives() {
        handler.handle(
                new StationStatusChangedEvent(
                        UUID.randomUUID(),
                        "STATION-001",
                        "OFFLINE",
                        "ONLINE",
                        Instant.parse(
                                "2026-09-14T03:00:00Z"
                        )
                )
        );

        var newerEventId =
                UUID.randomUUID();

        handler.handle(
                new StationStatusChangedEvent(
                        newerEventId,
                        "STATION-001",
                        "ONLINE",
                        "UNAVAILABLE",
                        Instant.parse(
                                "2026-09-14T03:05:00Z"
                        )
                )
        );

        var projection =
                repository
                        .findById(
                                "STATION-001"
                        )
                        .orElseThrow();

        assertThat(
                projection.getCurrentStatus()
        ).isEqualTo(
                "UNAVAILABLE"
        );

        assertThat(
                projection.getLastEventId()
        ).isEqualTo(
                newerEventId
        );

        assertThat(
                projection.getStatusChangedAt()
        ).isEqualTo(
                Instant.parse(
                        "2026-09-14T03:05:00Z"
                )
        );

        assertThat(
                repository.count()
        ).isEqualTo(
                1
        );

        assertThat(
                receiptRepository.count()
        ).isEqualTo(
                2
        );
    }

    @Test
    void shouldIgnoreOlderEvent() {
        var newestEventId =
                UUID.randomUUID();

        handler.handle(
                new StationStatusChangedEvent(
                        newestEventId,
                        "STATION-001",
                        "ONLINE",
                        "UNAVAILABLE",
                        Instant.parse(
                                "2026-09-14T03:10:00Z"
                        )
                )
        );

        handler.handle(
                new StationStatusChangedEvent(
                        UUID.randomUUID(),
                        "STATION-001",
                        "OFFLINE",
                        "ONLINE",
                        Instant.parse(
                                "2026-09-14T03:05:00Z"
                        )
                )
        );

        var projection =
                repository
                        .findById(
                                "STATION-001"
                        )
                        .orElseThrow();

        assertThat(
                projection.getCurrentStatus()
        ).isEqualTo(
                "UNAVAILABLE"
        );

        assertThat(
                projection.getLastEventId()
        ).isEqualTo(
                newestEventId
        );

        assertThat(
                projection.getStatusChangedAt()
        ).isEqualTo(
                Instant.parse(
                        "2026-09-14T03:10:00Z"
                )
        );

        assertThat(
                receiptRepository.count()
        ).isEqualTo(
                2
        );
    }

    @Test
    void shouldIgnoreImmediateDuplicateEvent() {
        var eventId =
                UUID.randomUUID();

        var event =
                new StationStatusChangedEvent(
                        eventId,
                        "STATION-001",
                        "OFFLINE",
                        "ONLINE",
                        Instant.parse(
                                "2026-09-14T03:00:00Z"
                        )
                );

        handler.handle(
                event
        );

        handler.handle(
                event
        );

        var projection =
                repository
                        .findById(
                                "STATION-001"
                        )
                        .orElseThrow();

        assertThat(
                repository.count()
        ).isEqualTo(
                1
        );

        assertThat(
                receiptRepository.count()
        ).isEqualTo(
                1
        );

        assertThat(
                projection.getLastEventId()
        ).isEqualTo(
                eventId
        );

        assertThat(
                projection.getCurrentStatus()
        ).isEqualTo(
                "ONLINE"
        );
    }

    @Test
    void shouldRejectCrossTenantUpdateWithoutCommittingReceipt() {
        var ownedEventId =
                UUID.randomUUID();

        handler.handle(
                new StationStatusChangedEvent(
                        ownedEventId,
                        "STATION-TENANT-001",
                        "org-alpha",
                        "OFFLINE",
                        "ONLINE",
                        Instant.parse(
                                "2026-12-01T08:00:00Z"
                        ),
                        1L
                )
        );

        var foreignEventId =
                UUID.randomUUID();

        assertThatThrownBy(
                () -> handler.handle(
                        new StationStatusChangedEvent(
                                foreignEventId,
                                "STATION-TENANT-001",
                                "org-beta",
                                "ONLINE",
                                "UNAVAILABLE",
                                Instant.parse(
                                        "2026-12-01T08:05:00Z"
                                ),
                                2L
                        )
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        ).hasMessageContaining(
                "cross-tenant"
        );

        assertThat(
                receiptRepository.existsById(
                        foreignEventId
                )
        ).isFalse();

        assertThat(
                receiptRepository.count()
        ).isEqualTo(
                1
        );

        var projection =
                repository
                        .findById(
                                "STATION-TENANT-001"
                        )
                        .orElseThrow();

        assertThat(
                projection.getOrganizationId()
        ).isEqualTo(
                "org-alpha"
        );

        assertThat(
                projection.getCurrentStatus()
        ).isEqualTo(
                "ONLINE"
        );

        assertThat(
                projection.getLastEventId()
        ).isEqualTo(
                ownedEventId
        );

        assertThat(
                projection.getSequenceNumber()
        ).isEqualTo(
                1L
        );

        var replayEventId =
                UUID.randomUUID();

        handler.handle(
                new StationStatusChangedEvent(
                        replayEventId,
                        "STATION-TENANT-001",
                        "org-alpha",
                        "ONLINE",
                        "UNAVAILABLE",
                        Instant.parse(
                                "2026-12-01T08:10:00Z"
                        ),
                        2L
                )
        );

        var afterReplay =
                repository
                        .findById(
                                "STATION-TENANT-001"
                        )
                        .orElseThrow();

        assertThat(
                afterReplay.getOrganizationId()
        ).isEqualTo(
                "org-alpha"
        );

        assertThat(
                afterReplay.getCurrentStatus()
        ).isEqualTo(
                "UNAVAILABLE"
        );

        assertThat(
                afterReplay.getLastEventId()
        ).isEqualTo(
                replayEventId
        );

        assertThat(
                receiptRepository.existsById(
                        replayEventId
                )
        ).isTrue();

        assertThat(
                receiptRepository.count()
        ).isEqualTo(
                2
        );
    }

    @Test
    void shouldRollbackReceiptWhenProjectionPersistenceFails() {
        var initialEventId =
                UUID.randomUUID();

        handler.handle(
                new StationStatusChangedEvent(
                        initialEventId,
                        "STATION-ROLLBACK-001",
                        "OFFLINE",
                        "ONLINE",
                        Instant.parse(
                                "2026-09-17T05:00:00Z"
                        )
                )
        );

        var failedEventId =
                UUID.randomUUID();

        var statusTooLongForDatabaseColumn =
                "X".repeat(
                        33
                );

        assertThatThrownBy(
                () -> handler.handle(
                        new StationStatusChangedEvent(
                                failedEventId,
                                "STATION-ROLLBACK-001",
                                "ONLINE",
                                statusTooLongForDatabaseColumn,
                                Instant.parse(
                                        "2026-09-17T05:05:00Z"
                                )
                        )
                )
        ).isInstanceOf(
                DataIntegrityViolationException.class
        );

        assertThat(
                receiptRepository.existsById(
                        failedEventId
                )
        ).isFalse();

        assertThat(
                receiptRepository.count()
        ).isEqualTo(
                1
        );

        var projection =
                repository
                        .findById(
                                "STATION-ROLLBACK-001"
                        )
                        .orElseThrow();

        assertThat(
                projection.getCurrentStatus()
        ).isEqualTo(
                "ONLINE"
        );

        assertThat(
                projection.getLastEventId()
        ).isEqualTo(
                initialEventId
        );

        assertThat(
                projection.getStatusChangedAt()
        ).isEqualTo(
                Instant.parse(
                        "2026-09-17T05:00:00Z"
                )
        );
    }
}