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
class PromotionMigrationTests {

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
    void createsTableAndRejectsLiveApplication() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO promotion_rules (
                        id, organization_id, kind, disclosure_text, percent_off,
                        effective_from, status, live_application_authorized, note
                    ) VALUES (
                        'promo_1', 'org_voltgrid_default', 'PERCENT_DISCOUNT', 'disclosed', 10,
                        NOW(), 'PUBLISHED_SANDBOX', FALSE, 'sandbox'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO promotion_rules (
                            id, organization_id, kind, disclosure_text, percent_off,
                            effective_from, status, live_application_authorized, note
                        ) VALUES (
                            'promo_bad', 'org_voltgrid_default', 'OFF_PEAK', 'disclosed', NULL,
                            NOW(), 'PUBLISHED_SANDBOX', TRUE, 'must fail'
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(52);
            }
        }
    }
}
