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
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class Vg205ListIndexAndRowVersionMigrationTests {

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
    void createsCompositeListIndexesAndRowVersionColumns() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            Set<String> indexes = new HashSet<>();
            try (ResultSet rs = connection.createStatement().executeQuery("""
                    SELECT indexname FROM pg_indexes
                    WHERE schemaname = 'public'
                      AND indexname IN (
                        'idx_charging_stations_org_id',
                        'idx_sites_organization_id',
                        'idx_org_memberships_org_id',
                        'idx_org_memberships_user_id',
                        'idx_charging_transactions_started'
                      )
                    """)) {
                while (rs.next()) {
                    indexes.add(rs.getString(1));
                }
            }

            assertThat(indexes).containsExactlyInAnyOrder(
                    "idx_charging_stations_org_id",
                    "idx_sites_organization_id",
                    "idx_org_memberships_org_id",
                    "idx_org_memberships_user_id",
                    "idx_charging_transactions_started"
            );

            assertThat(columnExists(connection, "charging_stations", "row_version")).isFalse();
            assertThat(columnExists(connection, "organization_memberships", "row_version")).isTrue();

            try (ResultSet version = connection.createStatement().executeQuery(
                    "SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1"
            )) {
                assertThat(version.next()).isTrue();
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(58);
            }
        }
    }

    private static boolean columnExists(Connection connection, String table, String column) throws Exception {
        try (ResultSet rs = connection.createStatement().executeQuery("""
                SELECT 1 FROM information_schema.columns
                WHERE table_name = '%s' AND column_name = '%s'
                """.formatted(table, column))) {
            return rs.next();
        }
    }
}
