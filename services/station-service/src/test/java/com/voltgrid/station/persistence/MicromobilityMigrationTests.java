package com.voltgrid.station.persistence;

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
class MicromobilityMigrationTests {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6")
            .withDatabaseName("voltgrid_station")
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
    void createsMicromobilityTablesAndRejectsBatterySwapTrue() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO micromobility_evse_capabilities (
                        id, organization_id, station_id, evse_id, supported_vehicle_class,
                        connector_type, supports_charging, supports_battery_swap,
                        capability_source, status
                    ) VALUES (
                        'mmc_1', 'org_voltgrid_default', 'ST-1', 1, 'TWO_WHEELER',
                        'GB/T-DC', TRUE, FALSE, 'survey', 'ACTIVE'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO micromobility_evse_capabilities (
                            id, organization_id, station_id, evse_id, supported_vehicle_class,
                            connector_type, supports_charging, supports_battery_swap,
                            capability_source, status
                        ) VALUES (
                            'mmc_bad', 'org_voltgrid_default', 'ST-1', 2, 'TWO_WHEELER',
                            'GB/T-DC', TRUE, TRUE, 'survey', 'ACTIVE'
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(47);
            }
        }
    }
}
