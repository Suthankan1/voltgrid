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
class V2gMigrationTests {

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
    void createsTableAndRejectsGridExportAuthorization() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO sites (id, organization_id, name, status, created_at)
                    VALUES ('site_v2g_1', 'org_voltgrid_default', 'V2G Site', 'ACTIVE', NOW())
                    ON CONFLICT (id) DO NOTHING
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO v2g_program_enrollments (
                        id, organization_id, site_id, station_id, evse_id, utility_program_id,
                        vehicle_compatible, evse_compatible, protocol_supports_bidirectional, driver_opt_in,
                        export_limit_watts, planned_export_watts, status, grid_export_authorized, rationale
                    ) VALUES (
                        'v2g_1', 'org_voltgrid_default', 'site_v2g_1', 'ST-1', 1, 'util-1',
                        TRUE, TRUE, TRUE, TRUE,
                        5000, 2000, 'OPT_IN_RECORDED', FALSE, 'shadow only'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO v2g_program_enrollments (
                            id, organization_id, site_id, station_id, evse_id, utility_program_id,
                            vehicle_compatible, evse_compatible, protocol_supports_bidirectional, driver_opt_in,
                            export_limit_watts, planned_export_watts, status, grid_export_authorized, rationale
                        ) VALUES (
                            'v2g_bad', 'org_voltgrid_default', 'site_v2g_1', 'ST-1', 1, 'util-1',
                            TRUE, TRUE, TRUE, TRUE,
                            5000, 2000, 'OPT_IN_RECORDED', TRUE, 'must fail'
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(49);
            }
        }
    }
}
