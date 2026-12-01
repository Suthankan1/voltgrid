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
class PredictiveMaintenanceMigrationTests {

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
    void createsAnomalyTableAndRejectsNonShadowMode() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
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
