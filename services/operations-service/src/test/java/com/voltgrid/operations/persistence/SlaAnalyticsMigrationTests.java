package com.voltgrid.operations.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class SlaAnalyticsMigrationTests {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6")
            .withDatabaseName("voltgrid_operations")
            .withUsername("voltgrid")
            .withPassword("voltgrid_dev");

    @BeforeAll
    static void migrate() {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();
    }

    @Test
    void rejectsHundredPercentOnZeroDenominator() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO sla_observation_windows (
                        id, organization_id, scope_type, window_start, window_end, timezone
                    ) VALUES (
                        'slaw_1', 'org_a', 'TENANT', NOW() - INTERVAL '1 hour', NOW(), 'Asia/Colombo'
                    )
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO sla_metric_snapshots (
                        id, organization_id, window_id, metric_type,
                        numerator, denominator, ratio_bps, sample_size, insufficient_data, provenance
                    ) VALUES (
                        'slam_ok', 'org_a', 'slaw_1', 'AVAILABILITY',
                        0, 0, NULL, 0, TRUE, 'no data'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO sla_metric_snapshots (
                            id, organization_id, window_id, metric_type,
                            numerator, denominator, ratio_bps, sample_size, insufficient_data, provenance
                        ) VALUES (
                            'slam_bad', 'org_a', 'slaw_1', 'STALE_RATE',
                            0, 0, 10000, 0, FALSE, 'fake 100%'
                        )
                        """);
            } catch (Exception error) {
                rejected = true;
            }
            assertThat(rejected).isTrue();

            try (ResultSet version = connection.createStatement().executeQuery(
                    "SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1"
            )) {
                assertThat(version.next()).isTrue();
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(11);
            }
        }
    }
}
