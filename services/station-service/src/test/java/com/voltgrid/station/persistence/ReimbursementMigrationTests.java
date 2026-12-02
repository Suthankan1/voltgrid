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
class ReimbursementMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsReimbursementTablesAndEnforcesUniqueEvidence() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO fleets (id, organization_id, name, status)
                    VALUES ('fleet_reimb_1', 'org_voltgrid_default', 'Reimb Fleet', 'ACTIVE')
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO fleet_reimbursement_policies (
                        id, organization_id, fleet_id, version, charging_type,
                        currency, rate_minor_per_kwh, status, effective_from
                    ) VALUES (
                        'rpol_1', 'org_voltgrid_default', 'fleet_reimb_1', 1, 'HOME',
                        'LKR', 5000, 'ACTIVE', NOW()
                    )
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO fleet_reimbursement_claims (
                        id, organization_id, fleet_id, policy_id, driver_subject_id,
                        charging_type, evidence_ref, energy_wh, claimed_minor, currency,
                        status, policy_snapshot
                    ) VALUES (
                        'rclaim_1', 'org_voltgrid_default', 'fleet_reimb_1',
                        'rpol_1', 'driver-1', 'HOME', 'evd-unique', 1000, 5000, 'LKR',
                        'SUBMITTED', 'snapshot'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO fleet_reimbursement_claims (
                            id, organization_id, fleet_id, policy_id, driver_subject_id,
                            charging_type, evidence_ref, energy_wh, claimed_minor, currency,
                            status, policy_snapshot
                        ) VALUES (
                            'rclaim_dup', 'org_voltgrid_default', 'fleet_reimb_1',
                            'rpol_1', 'driver-2', 'HOME', 'evd-unique', 1000, 5000, 'LKR',
                            'SUBMITTED', 'snapshot'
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(41);
            }
        }
    }
}
