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
class DriverSessionOwnershipMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsImmutableOwnershipTableAndEnforcesSessionUniqueness() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO charging_stations (id, name, status)
                    VALUES ('STATION-DRV06', 'DRV-06 Station', 'ONLINE')
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO charging_transactions (
                        station_id, transaction_id, evse_id, connector_id, status, started_at, last_sequence_number
                    ) VALUES (
                        'STATION-DRV06', 'tx-drv06', 1, 1, 'ENDED', NOW(), 2
                    )
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO driver_session_ownership (
                        id, organization_id, driver_subject_id, station_id, transaction_id,
                        linked_at, linkage_source, authorization_token_fingerprint
                    ) VALUES (
                        'own_drv06', 'org_voltgrid_default', 'driver-subject-1',
                        'STATION-DRV06', 'tx-drv06', NOW(), 'AUTHORIZATION_ACCEPT', 'fp-1'
                    )
                    """);

            try (ResultSet row = connection.createStatement().executeQuery("""
                    SELECT driver_subject_id, linkage_source
                    FROM driver_session_ownership WHERE id = 'own_drv06'
                    """)) {
                assertThat(row.next()).isTrue();
                assertThat(row.getString("driver_subject_id")).isEqualTo("driver-subject-1");
                assertThat(row.getString("linkage_source")).isEqualTo("AUTHORIZATION_ACCEPT");
            }

            boolean rejectedDuplicate = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO driver_session_ownership (
                            id, organization_id, driver_subject_id, station_id, transaction_id,
                            linked_at, linkage_source
                        ) VALUES (
                            'own_drv06_dup', 'org_voltgrid_default', 'driver-subject-2',
                            'STATION-DRV06', 'tx-drv06', NOW(), 'REMOTE_START_ACCEPT'
                        )
                        """);
            } catch (Exception error) {
                rejectedDuplicate = true;
            }
            assertThat(rejectedDuplicate).isTrue();

            boolean rejectedBlankSubject = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO driver_session_ownership (
                            id, organization_id, driver_subject_id, station_id, transaction_id,
                            linked_at, linkage_source
                        ) VALUES (
                            'own_blank', 'org_voltgrid_default', '   ',
                            'STATION-DRV06', 'tx-drv06', NOW(), 'AUTHORIZATION_ACCEPT'
                        )
                        """);
            } catch (Exception error) {
                rejectedBlankSubject = true;
            }
            assertThat(rejectedBlankSubject).isTrue();
        }
    }
}
