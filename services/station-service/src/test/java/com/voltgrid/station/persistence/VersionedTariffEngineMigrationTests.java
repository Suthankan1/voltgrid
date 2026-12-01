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
class VersionedTariffEngineMigrationTests {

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
    void createsTariffTablesWithLkrAndScopeGuards() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            try (ResultSet tables = connection.getMetaData().getTables(null, "public", "tariff_versions", null)) {
                assertThat(tables.next()).isTrue();
            }
            try (ResultSet tables = connection.getMetaData().getTables(null, "public", "tariff_quote_snapshots", null)) {
                assertThat(tables.next()).isTrue();
            }

            connection.createStatement().executeUpdate("""
                    INSERT INTO tariff_versions (
                        id, organization_id, scope, version, currency, timezone, rounding_policy,
                        effective_from, status, components_json, created_by
                    ) VALUES (
                        'tariff_mig_1', 'org_voltgrid_default', 'ORGANIZATION', 1, 'LKR', 'Asia/Colombo',
                        'HALF_UP_SCALE_2', NOW(), 'ACTIVE',
                        '[{"type":"SESSION","unitPriceLkr":"100.00"}]', 'tester'
                    )
                    """);

            try (ResultSet row = connection.createStatement().executeQuery("""
                    SELECT currency, rounding_policy, scope FROM tariff_versions WHERE id = 'tariff_mig_1'
                    """)) {
                assertThat(row.next()).isTrue();
                assertThat(row.getString("currency")).isEqualTo("LKR");
                assertThat(row.getString("rounding_policy")).isEqualTo("HALF_UP_SCALE_2");
                assertThat(row.getString("scope")).isEqualTo("ORGANIZATION");
            }

            boolean rejectedBadScope = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO tariff_versions (
                            id, organization_id, scope, version, currency, timezone, rounding_policy,
                            effective_from, status, components_json, created_by, site_id
                        ) VALUES (
                            'tariff_bad', 'org_voltgrid_default', 'ORGANIZATION', 2, 'LKR', 'Asia/Colombo',
                            'HALF_UP_SCALE_2', NOW(), 'ACTIVE', '[]', 'tester', 'site_x'
                        )
                        """);
            } catch (Exception error) {
                rejectedBadScope = true;
            }
            assertThat(rejectedBadScope).isTrue();

            connection.createStatement().executeUpdate("""
                    INSERT INTO tariff_quote_snapshots (
                        id, organization_id, tariff_version_id, quoted_at, timezone, currency,
                        rounding_policy, components_json, usage_json, bill_json, total_lkr, outcome
                    ) VALUES (
                        'quote_mig_1', 'org_voltgrid_default', 'tariff_mig_1', NOW(), 'Asia/Colombo', 'LKR',
                        'HALF_UP_SCALE_2', '[]', '{}', '{}', 100.00, 'CALCULATED'
                    )
                    """);

            try (ResultSet row = connection.createStatement().executeQuery("""
                    SELECT total_lkr, outcome FROM tariff_quote_snapshots WHERE id = 'quote_mig_1'
                    """)) {
                assertThat(row.next()).isTrue();
                assertThat(row.getBigDecimal("total_lkr")).isEqualByComparingTo("100.00");
                assertThat(row.getString("outcome")).isEqualTo("CALCULATED");
            }
        }
    }
}
