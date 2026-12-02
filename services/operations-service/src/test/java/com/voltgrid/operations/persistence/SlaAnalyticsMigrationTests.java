package com.voltgrid.operations.persistence;

import com.voltgrid.operations.TestPostgresCluster;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
class SlaAnalyticsMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void rejectsHundredPercentOnZeroDenominator() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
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
