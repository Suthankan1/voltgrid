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
class CorporateAllowanceMigrationTests {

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
    void createsAllowanceTablesAndEnforcesUniqueOperationRef() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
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
