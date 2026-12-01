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
class DriverVehicleProfileMigrationTests {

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
    void createsVehicleTablesAndEnforcesDefaultAndSourceRules() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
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
