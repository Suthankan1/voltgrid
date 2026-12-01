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
class LicensedGatewayMigrationTests {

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
    void createsTableRejectsLiveCaptureAndPanColumnsAbsent() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO licensed_gateway_payment_intents (
                        id, organization_id, idempotency_key, session_or_order_id, payment_option,
                        amount_lkr, currency_code, expires_at, status, live_capture_authorized, disclosure_note
                    ) VALUES (
                        'lgw_1', 'org_voltgrid_default', 'idem-1', 'sess-1', 'HOSTED_CARD_CHECKOUT',
                        500.00, 'LKR', NOW() + INTERVAL '30 minute', 'CREATED_SANDBOX', FALSE, 'sandbox'
                    )
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO licensed_gateway_payment_intents (
                        id, organization_id, idempotency_key, session_or_order_id, payment_option,
                        amount_lkr, currency_code, expires_at, status, live_capture_authorized, disclosure_note
                    ) VALUES (
                        'lgw_2', 'org_voltgrid_default', 'idem-2', 'sess-2', 'BANK_ACCOUNT_REDIRECT',
                        100.00, 'LKR', NOW() + INTERVAL '30 minute', 'CREATED_SANDBOX', FALSE, 'sandbox bank'
                    )
                    """);

            boolean liveRejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO licensed_gateway_payment_intents (
                            id, organization_id, idempotency_key, session_or_order_id, payment_option,
                            amount_lkr, currency_code, expires_at, status, live_capture_authorized, disclosure_note
                        ) VALUES (
                            'lgw_bad', 'org_voltgrid_default', 'idem-3', 'sess-3', 'HOSTED_CARD_CHECKOUT',
                            10.00, 'LKR', NOW() + INTERVAL '30 minute', 'CREATED_SANDBOX', TRUE, 'must fail'
                        )
                        """);
            } catch (Exception error) {
                liveRejected = true;
            }
            assertThat(liveRejected).isTrue();

            try (ResultSet columns = connection.createStatement().executeQuery("""
                    SELECT column_name FROM information_schema.columns
                    WHERE table_name = 'licensed_gateway_payment_intents'
                    """)) {
                java.util.Set<String> names = new java.util.HashSet<>();
                while (columns.next()) {
                    names.add(columns.getString(1).toLowerCase());
                }
                assertThat(names).doesNotContain("pan", "cvv", "card_number", "card_cvv");
            }

            try (ResultSet version = connection.createStatement().executeQuery(
                    "SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1"
            )) {
                assertThat(version.next()).isTrue();
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(56);
            }
        }
    }
}
