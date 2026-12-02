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
class DriverVehicleProfileMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsVehicleTablesAndEnforcesDefaultAndSourceRules() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO driver_vehicles (
                        id, organization_id, driver_subject_id, display_name,
                        connector_standard, power_type, attribute_source, is_default, status
                    ) VALUES (
                        'veh_1', 'org_voltgrid_default', 'driver-1', 'Leaf',
                        'CCS2', 'DC', 'USER_DECLARED', TRUE, 'ACTIVE'
                    )
                    """);

            boolean rejectedSecondDefault = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO driver_vehicles (
                            id, organization_id, driver_subject_id, display_name,
                            attribute_source, is_default, status
                        ) VALUES (
                            'veh_2', 'org_voltgrid_default', 'driver-1', 'Zoe',
                            'USER_DECLARED', TRUE, 'ACTIVE'
                        )
                        """);
            } catch (Exception error) {
                rejectedSecondDefault = true;
            }
            assertThat(rejectedSecondDefault).isTrue();

            boolean rejectedCatalogueWithoutRef = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO driver_vehicles (
                            id, organization_id, driver_subject_id, display_name,
                            attribute_source, is_default, status
                        ) VALUES (
                            'veh_bad', 'org_voltgrid_default', 'driver-1', 'Bad',
                            'CATALOGUE_REF', FALSE, 'ACTIVE'
                        )
                        """);
            } catch (Exception error) {
                rejectedCatalogueWithoutRef = true;
            }
            assertThat(rejectedCatalogueWithoutRef).isTrue();

            try (ResultSet version = connection.createStatement().executeQuery(
                    "SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1"
            )) {
                assertThat(version.next()).isTrue();
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(36);
            }
        }
    }
}
