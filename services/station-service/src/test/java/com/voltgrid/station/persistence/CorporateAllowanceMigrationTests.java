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
class CorporateAllowanceMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsAllowanceTablesAndEnforcesUniqueOperationRef() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO fleets (id, organization_id, name, status)
                    VALUES ('flt_allow_1', 'org_voltgrid_default', 'Allowance Fleet', 'ACTIVE')
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO fleet_allowance_rules (
                        id, organization_id, fleet_id, version, currency, period_timezone,
                        period_start, period_end, budget_minor, scope_type, status
                    ) VALUES (
                        'far_1', 'org_voltgrid_default', 'flt_allow_1', 1, 'LKR', 'Asia/Colombo',
                        NOW() - INTERVAL '1 day', NOW() + INTERVAL '30 days', 10000, 'FLEET', 'ACTIVE'
                    )
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO fleet_allowance_ledger (
                        id, organization_id, fleet_id, rule_id, operation, amount_minor,
                        operation_ref, actor_id
                    ) VALUES (
                        'fal_1', 'org_voltgrid_default', 'flt_allow_1', 'far_1', 'RESERVE', 1000,
                        'op-unique-1', 'actor-1'
                    )
                    """);

            boolean rejectedDup = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO fleet_allowance_ledger (
                            id, organization_id, fleet_id, rule_id, operation, amount_minor,
                            operation_ref, actor_id
                        ) VALUES (
                            'fal_dup', 'org_voltgrid_default', 'flt_allow_1', 'far_1', 'RESERVE', 1000,
                            'op-unique-1', 'actor-1'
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(38);
            }
        }
    }
}
