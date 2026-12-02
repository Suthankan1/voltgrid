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
class FleetDepotMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsFleetTablesAndEnforcesAssignmentWindow() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO fleets (id, organization_id, name, status)
                    VALUES ('flt_1', 'org_voltgrid_default', 'Pilot Fleet', 'ACTIVE')
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO fleet_vehicle_assignments (
                        id, organization_id, fleet_id, vehicle_id, driver_subject_id,
                        effective_from, effective_to
                    ) VALUES (
                        'fva_1', 'org_voltgrid_default', 'flt_1', 'veh_1', 'driver-1',
                        NOW() - INTERVAL '1 day', NULL
                    )
                    """);

            boolean rejectedBadWindow = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO fleet_vehicle_assignments (
                            id, organization_id, fleet_id, vehicle_id, effective_from, effective_to
                        ) VALUES (
                            'fva_bad', 'org_voltgrid_default', 'flt_1', 'veh_2',
                            NOW(), NOW() - INTERVAL '1 hour'
                        )
                        """);
            } catch (Exception error) {
                rejectedBadWindow = true;
            }
            assertThat(rejectedBadWindow).isTrue();

            try (ResultSet version = connection.createStatement().executeQuery(
                    "SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1"
            )) {
                assertThat(version.next()).isTrue();
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(37);
            }
        }
    }
}
