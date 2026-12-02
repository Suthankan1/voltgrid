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
class SettlementExportMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsSettlementTablesAndEnforcesNetIdentity() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO settlement_period_snapshots (
                        id, organization_id, scope_type, period_start, period_end, currency,
                        gross_minor, refund_minor, fee_minor, net_minor,
                        source_entry_count, missing_source_count, status
                    ) VALUES (
                        'sps_1', 'org_voltgrid_default', 'CPO',
                        NOW() - INTERVAL '1 day', NOW(), 'LKR',
                        10000, 1000, 200, 8800,
                        3, 0, 'OPEN'
                    )
                    """);

            boolean rejectedBadNet = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO settlement_period_snapshots (
                            id, organization_id, scope_type, period_start, period_end, currency,
                            gross_minor, refund_minor, fee_minor, net_minor,
                            source_entry_count, missing_source_count, status
                        ) VALUES (
                            'sps_bad', 'org_voltgrid_default', 'CPO',
                            NOW() - INTERVAL '2 day', NOW() - INTERVAL '1 day', 'LKR',
                            10000, 1000, 200, 9999,
                            1, 0, 'OPEN'
                        )
                        """);
            } catch (Exception error) {
                rejectedBadNet = true;
            }
            assertThat(rejectedBadNet).isTrue();

            try (ResultSet version = connection.createStatement().executeQuery(
                    "SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1"
            )) {
                assertThat(version.next()).isTrue();
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(39);
            }
        }
    }
}
