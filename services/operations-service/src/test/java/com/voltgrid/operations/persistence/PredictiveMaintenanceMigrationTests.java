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
class PredictiveMaintenanceMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsAnomalyTableAndRejectsNonShadowMode() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO maintenance_anomaly_alerts (
                        id, organization_id, station_id, rule_code, severity,
                        evidence, sample_size, mode, review_status
                    ) VALUES (
                        'maa_1', 'org_a', 'ST-1', 'STALE_TELEMETRY_BURST', 'MEDIUM',
                        'samples=5', 5, 'SHADOW', 'PENDING'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO maintenance_anomaly_alerts (
                            id, organization_id, station_id, rule_code, severity,
                            evidence, sample_size, mode, review_status
                        ) VALUES (
                            'maa_bad', 'org_a', 'ST-1', 'STALE_TELEMETRY_BURST', 'HIGH',
                            'auto', 10, 'ACTIVE', 'PENDING'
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(12);
            }
        }
    }
}
