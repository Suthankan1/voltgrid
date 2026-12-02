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
class WaitlistMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsWaitlistTableAndEnforcesUniqueActiveDriver() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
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
