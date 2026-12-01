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
class SmartChargingMigrationTests {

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
    void createsScheduleTableAndRejectsReadinessGuarantee() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO sites (id, organization_id, name, status, created_at)
                    VALUES ('site_scs_1', 'org_voltgrid_default', 'SCS Site', 'ACTIVE', NOW())
                    ON CONFLICT (id) DO NOTHING
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO smart_charging_schedules (
                        id, organization_id, site_id, station_id, evse_id,
                        departure_at, energy_need_wh, site_limit_amps, planned_amps,
                        status, feasibility_note, readiness_guaranteed
                    ) VALUES (
                        'scs_1', 'org_voltgrid_default', 'site_scs_1', 'ST-1', 1,
                        NOW() + INTERVAL '4 hour', 10000, 32, 16,
                        'FEASIBLE', 'ok; not guaranteed', FALSE
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO smart_charging_schedules (
                            id, organization_id, site_id, station_id, evse_id,
                            departure_at, energy_need_wh, site_limit_amps, planned_amps,
                            status, feasibility_note, readiness_guaranteed
                        ) VALUES (
                            'scs_bad', 'org_voltgrid_default', 'site_scs_1', 'ST-1', 1,
                            NOW() + INTERVAL '4 hour', 10000, 32, 16,
                            'FEASIBLE', 'fake guarantee', TRUE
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(46);
            }
        }
    }
}
