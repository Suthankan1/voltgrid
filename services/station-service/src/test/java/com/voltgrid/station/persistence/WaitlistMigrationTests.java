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
class WaitlistMigrationTests {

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
    void createsWaitlistTableAndEnforcesUniqueActiveDriver() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO waitlist_entries (
                        id, organization_id, driver_subject_id, station_id, evse_id,
                        position, status, expires_at, eta_sample_size, eta_uncertain
                    ) VALUES (
                        'wl_1', 'org_voltgrid_default', 'driver-1', 'ST-1', 1,
                        1, 'WAITING', NOW() + INTERVAL '30 minute', 0, TRUE
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO waitlist_entries (
                            id, organization_id, driver_subject_id, station_id, evse_id,
                            position, status, expires_at, eta_sample_size, eta_uncertain
                        ) VALUES (
                            'wl_dup', 'org_voltgrid_default', 'driver-1', 'ST-1', 1,
                            2, 'WAITING', NOW() + INTERVAL '30 minute', 0, TRUE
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(45);
            }
        }
    }
}
