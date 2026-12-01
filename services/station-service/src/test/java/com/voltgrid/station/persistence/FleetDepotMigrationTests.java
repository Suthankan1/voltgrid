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
class FleetDepotMigrationTests {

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
    void createsFleetTablesAndEnforcesAssignmentWindow() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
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
