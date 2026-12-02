package com.voltgrid.station.persistence;

import com.voltgrid.station.support.TestPostgresCluster;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
class MicromobilityMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsMicromobilityTablesAndRejectsBatterySwapTrue() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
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
