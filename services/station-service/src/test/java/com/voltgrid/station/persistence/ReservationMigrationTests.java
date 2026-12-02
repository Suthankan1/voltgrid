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
class ReservationMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsReservationsTableAndEnforcesIdempotency() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO reservations (
                        id, organization_id, driver_subject_id, station_id, evse_id, status,
                        window_start, window_end, expires_at, idempotency_key, fee_disclosure, capability_ok
                    ) VALUES (
                        'rsv_1', 'org_voltgrid_default', 'driver-1', 'ST-1', 1, 'REQUESTED',
                        NOW() + INTERVAL '1 hour', NOW() + INTERVAL '2 hour', NOW() + INTERVAL '15 minute',
                        'idem-1', 'fees disclosed', TRUE
                    )
                    """);

            boolean rejectedDup = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO reservations (
                            id, organization_id, driver_subject_id, station_id, evse_id, status,
                            window_start, window_end, expires_at, idempotency_key, fee_disclosure, capability_ok
                        ) VALUES (
                            'rsv_dup', 'org_voltgrid_default', 'driver-2', 'ST-1', 1, 'REQUESTED',
                            NOW() + INTERVAL '3 hour', NOW() + INTERVAL '4 hour', NOW() + INTERVAL '15 minute',
                            'idem-1', 'fees disclosed', TRUE
                        )
                        """);
            } catch (Exception error) {
                rejectedDup = true;
            }
            assertThat(rejectedDup).isTrue();

            try (ResultSet version = connection.createStatement().executeQuery(
                    "SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1"
            )) {
                assertThat(version.next()).isTrue();
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(40);
            }
        }
    }
}
