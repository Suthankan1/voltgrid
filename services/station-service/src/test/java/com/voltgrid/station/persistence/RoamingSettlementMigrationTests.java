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
class RoamingSettlementMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsTableAndRejectsLiveSettlement() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO roaming_cdr_reconcile_records (
                        id, organization_id, partner_party_id, cdr_id, tariff_version_id,
                        expected_amount_lkr, partner_amount_lkr, status, live_settlement_authorized, note
                    ) VALUES (
                        'rcr_1', 'org_voltgrid_default', 'NL*AVA', 'cdr-1', 'tv-1',
                        100.00, 100.00, 'MATCHED_SANDBOX', FALSE, 'sandbox'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO roaming_cdr_reconcile_records (
                            id, organization_id, partner_party_id, cdr_id, tariff_version_id,
                            expected_amount_lkr, partner_amount_lkr, status, live_settlement_authorized, note
                        ) VALUES (
                            'rcr_bad', 'org_voltgrid_default', 'NL*AVA', 'cdr-2', 'tv-1',
                            100.00, 100.00, 'MATCHED_SANDBOX', TRUE, 'must fail'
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(55);
            }
        }
    }
}
