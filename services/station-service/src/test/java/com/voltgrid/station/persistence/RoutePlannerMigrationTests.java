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
class RoutePlannerMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsRouteTablesAndRejectsBlankUncertainty() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO route_plan_requests (
                        id, organization_id, driver_subject_id,
                        origin_lat, origin_lon, dest_lat, dest_lon,
                        location_consent, status, uncertainty_note
                    ) VALUES (
                        'rplan_1', 'org_voltgrid_default', 'driver-1',
                        6.9, 79.8, 7.2, 80.6,
                        TRUE, 'PLANNED_SYNTHETIC', 'uncertain; no SoC guarantee'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO route_plan_requests (
                            id, organization_id, driver_subject_id,
                            origin_lat, origin_lon, dest_lat, dest_lon,
                            location_consent, status, uncertainty_note
                        ) VALUES (
                            'rplan_bad', 'org_voltgrid_default', 'driver-1',
                            6.9, 79.8, 7.2, 80.6,
                            TRUE, 'PLANNED_SYNTHETIC', '   '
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(44);
            }
        }
    }
}
