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
class WalletMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsTableAndRejectsLiveMoneyMovement() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO wallet_accounts (
                        id, organization_id, owner_subject_id, available_balance_lkr, held_balance_lkr,
                        status, live_money_movement_authorized, note
                    ) VALUES (
                        'wal_1', 'org_voltgrid_default', 'driver-1', 0, 0,
                        'ACTIVE_SANDBOX', FALSE, 'sandbox'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO wallet_accounts (
                            id, organization_id, owner_subject_id, available_balance_lkr, held_balance_lkr,
                            status, live_money_movement_authorized, note
                        ) VALUES (
                            'wal_bad', 'org_voltgrid_default', 'driver-2', 0, 0,
                            'ACTIVE_SANDBOX', TRUE, 'must fail'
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(53);
            }
        }
    }
}
