package com.voltgrid.station.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * ENG-201-04: prove automatic stale/offline uses the same transactional
 * station-status + outbox path as explicit disconnect, including rollback.
 */
@SpringBootTest(
        properties = {
                "voltgrid.kafka.outbox.relay-enabled=false"
        }
)
@Testcontainers
class StationLivenessOfflineOutboxIntegrationTests {

    private static final String COMMIT_STATION_ID =
            "STATION-STALE-OUTBOX-COMMIT";

    private static final String ROLLBACK_STATION_ID =
            "STATION-STALE-OUTBOX-ROLLBACK";

    private static final String FRESH_STATION_ID =
            "STATION-STALE-OUTBOX-FRESH";

    private static final String ROLLBACK_CONSTRAINT =
            "chk_test_reject_stale_rollback_station";

    private static final Instant STALE_LAST_SEEN_AT =
            Instant.parse("2026-09-22T06:00:00Z");

    private static final Instant FRESH_LAST_SEEN_AT =
            Instant.parse("2026-09-22T06:59:00Z");

    private static final Instant SCAN_NOW =
            Instant.parse("2026-09-22T07:00:00Z");

    private static final Duration STALE_AFTER = Duration.ofMinutes(30);

    @Container
    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:18.6")
                    .withDatabaseName("voltgrid_station")
                    .withUsername("voltgrid")
                    .withPassword("voltgrid_dev");

    @DynamicPropertySource
    static void configurePostgres(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private StationLivenessService livenessService;

    @Autowired
    private StationConnectivityService connectivityService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute(
                """
                ALTER TABLE outbox_events
                DROP CONSTRAINT IF EXISTS chk_test_reject_stale_rollback_station
                """
        );

        jdbcTemplate.update(
                """
                DELETE FROM outbox_events
                WHERE aggregate_id IN (?, ?, ?)
                """,
                COMMIT_STATION_ID,
                ROLLBACK_STATION_ID,
                FRESH_STATION_ID
        );

        jdbcTemplate.update(
                """
                DELETE FROM charging_stations
                WHERE id IN (?, ?, ?)
                """,
                COMMIT_STATION_ID,
                ROLLBACK_STATION_ID,
                FRESH_STATION_ID
        );
    }

    @Test
    void shouldCommitStaleOfflineStatusAndOutboxEventTogether() {
        insertOnlineStation(COMMIT_STATION_ID, "Stale Commit Station", STALE_LAST_SEEN_AT, 7L, 3L);

        int marked = livenessService.markStaleStationsOffline(SCAN_NOW, STALE_AFTER);
        assertThat(marked).isEqualTo(1);

        assertThat(stationStatus(COMMIT_STATION_ID)).isEqualTo("OFFLINE");
        assertThat(connectionGeneration(COMMIT_STATION_ID)).isEqualTo(7L);
        assertThat(statusSequence(COMMIT_STATION_ID)).isEqualTo(4L);

        assertThat(outboxCount(COMMIT_STATION_ID)).isEqualTo(1L);
        assertThat(outboxPayload(COMMIT_STATION_ID, "previousStatus")).isEqualTo("ONLINE");
        assertThat(outboxPayload(COMMIT_STATION_ID, "currentStatus")).isEqualTo("OFFLINE");
        assertThat(outboxEventType(COMMIT_STATION_ID)).isEqualTo("StationStatusChanged");
        assertThat(outboxPublished(COMMIT_STATION_ID)).isFalse();
        assertThat(outboxStatusSequence(COMMIT_STATION_ID)).isEqualTo("4");
    }

    @Test
    void shouldMatchExplicitDisconnectOutboxContract() {
        insertOnlineStation(COMMIT_STATION_ID, "Stale Path Station", STALE_LAST_SEEN_AT, 2L, 10L);

        assertThat(livenessService.markStaleStationsOffline(SCAN_NOW, STALE_AFTER)).isEqualTo(1);

        insertOnlineStation(FRESH_STATION_ID, "Explicit Path Station", STALE_LAST_SEEN_AT, 2L, 10L);
        connectivityService.markOffline(FRESH_STATION_ID);

        assertThat(outboxEventType(COMMIT_STATION_ID)).isEqualTo(outboxEventType(FRESH_STATION_ID));
        assertThat(outboxPayload(COMMIT_STATION_ID, "previousStatus"))
                .isEqualTo(outboxPayload(FRESH_STATION_ID, "previousStatus"))
                .isEqualTo("ONLINE");
        assertThat(outboxPayload(COMMIT_STATION_ID, "currentStatus"))
                .isEqualTo(outboxPayload(FRESH_STATION_ID, "currentStatus"))
                .isEqualTo("OFFLINE");
        assertThat(outboxStatusSequence(COMMIT_STATION_ID))
                .isEqualTo(outboxStatusSequence(FRESH_STATION_ID))
                .isEqualTo("11");
        assertThat(stationStatus(COMMIT_STATION_ID)).isEqualTo("OFFLINE");
        assertThat(stationStatus(FRESH_STATION_ID)).isEqualTo("OFFLINE");
    }

    @Test
    void shouldSkipWhenLockedRowRefreshedByHeartbeat() {
        insertOnlineStation(FRESH_STATION_ID, "Fresh Heartbeat Station", FRESH_LAST_SEEN_AT, 5L, 1L);

        int marked = livenessService.markStaleStationsOffline(SCAN_NOW, STALE_AFTER);
        assertThat(marked).isZero();
        assertThat(stationStatus(FRESH_STATION_ID)).isEqualTo("ONLINE");
        assertThat(outboxCount(FRESH_STATION_ID)).isZero();
        assertThat(connectionGeneration(FRESH_STATION_ID)).isEqualTo(5L);
        assertThat(statusSequence(FRESH_STATION_ID)).isEqualTo(1L);
    }

    @Test
    void shouldRollbackStaleOfflineWhenOutboxInsertFails() {
        insertOnlineStation(ROLLBACK_STATION_ID, "Stale Rollback Station", STALE_LAST_SEEN_AT, 9L, 2L);

        jdbcTemplate.execute(
                """
                ALTER TABLE outbox_events
                ADD CONSTRAINT chk_test_reject_stale_rollback_station
                CHECK (
                    aggregate_id <> 'STATION-STALE-OUTBOX-ROLLBACK'
                )
                """
        );

        try {
            assertThatThrownBy(
                    () -> livenessService.markStaleStationsOffline(SCAN_NOW, STALE_AFTER)
            ).isInstanceOf(RuntimeException.class);

            assertThat(stationStatus(ROLLBACK_STATION_ID)).isEqualTo("ONLINE");
            assertThat(connectionGeneration(ROLLBACK_STATION_ID)).isEqualTo(9L);
            assertThat(statusSequence(ROLLBACK_STATION_ID)).isEqualTo(2L);
            assertThat(outboxCount(ROLLBACK_STATION_ID)).isZero();
        } finally {
            jdbcTemplate.execute(
                    """
                    ALTER TABLE outbox_events
                    DROP CONSTRAINT IF EXISTS chk_test_reject_stale_rollback_station
                    """
            );
        }
    }

    private void insertOnlineStation(
            String stationId,
            String stationName,
            Instant lastSeenAt,
            long connectionGeneration,
            long statusSequence
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO charging_stations (
                    id,
                    name,
                    status,
                    last_seen_at,
                    connection_generation,
                    status_sequence_number
                )
                VALUES (?, ?, 'ONLINE', ?, ?, ?)
                """,
                stationId,
                stationName,
                OffsetDateTime.ofInstant(lastSeenAt, java.time.ZoneOffset.UTC),
                connectionGeneration,
                statusSequence
        );
    }

    private String stationStatus(String stationId) {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM charging_stations WHERE id = ?",
                String.class,
                stationId
        );
    }

    private Long connectionGeneration(String stationId) {
        return jdbcTemplate.queryForObject(
                "SELECT connection_generation FROM charging_stations WHERE id = ?",
                Long.class,
                stationId
        );
    }

    private Long statusSequence(String stationId) {
        return jdbcTemplate.queryForObject(
                "SELECT status_sequence_number FROM charging_stations WHERE id = ?",
                Long.class,
                stationId
        );
    }

    private Long outboxCount(String stationId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM outbox_events WHERE aggregate_id = ?",
                Long.class,
                stationId
        );
    }

    private String outboxPayload(String stationId, String field) {
        return jdbcTemplate.queryForObject(
                "SELECT payload ->> ? FROM outbox_events WHERE aggregate_id = ?",
                String.class,
                field,
                stationId
        );
    }

    private String outboxEventType(String stationId) {
        return jdbcTemplate.queryForObject(
                "SELECT event_type FROM outbox_events WHERE aggregate_id = ?",
                String.class,
                stationId
        );
    }

    private String outboxStatusSequence(String stationId) {
        return jdbcTemplate.queryForObject(
                "SELECT payload ->> 'sequenceNumber' FROM outbox_events WHERE aggregate_id = ?",
                String.class,
                stationId
        );
    }

    private Boolean outboxPublished(String stationId) {
        return jdbcTemplate.queryForObject(
                "SELECT published_at IS NOT NULL FROM outbox_events WHERE aggregate_id = ?",
                Boolean.class,
                stationId
        );
    }
}
