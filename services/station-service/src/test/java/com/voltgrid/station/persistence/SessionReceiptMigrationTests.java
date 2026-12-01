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
class SessionReceiptMigrationTests {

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
    void createsReceiptTablesAndRejectsSettledWithoutPaymentIntent() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO charging_stations (id, name, status)
                    VALUES ('STATION-PAY05', 'PAY-05 Station', 'ONLINE')
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO tariff_versions (
                        id, organization_id, scope, version, currency, timezone, rounding_policy,
                        effective_from, status, components_json, created_by
                    ) VALUES (
                        'tariff_pay05', 'org_voltgrid_default', 'ORGANIZATION', 1, 'LKR', 'Asia/Colombo',
                        'HALF_UP_SCALE_2', NOW(), 'ACTIVE',
                        '[{"type":"SESSION","unitPriceLkr":"100.00"}]', 'tester'
                    )
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO tariff_quote_snapshots (
                        id, organization_id, tariff_version_id, quoted_at, timezone, currency,
                        rounding_policy, components_json, usage_json, bill_json, total_lkr, outcome
                    ) VALUES (
                        'quote_pay05', 'org_voltgrid_default', 'tariff_pay05', NOW(), 'Asia/Colombo', 'LKR',
                        'HALF_UP_SCALE_2', '[]', '{}', '{}', 100.00, 'CALCULATED'
                    )
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO session_receipts (
                        id, organization_id, receipt_number, receipt_sequence, station_id, transaction_id,
                        quote_id, tariff_version_id, currency, timezone, rounding_policy,
                        lifecycle_status, payment_status, components_json, usage_json, bill_json,
                        total_lkr, issued_at, created_by
                    ) VALUES (
                        'receipt_pay05', 'org_voltgrid_default', 'VG-R-TEST-2026-000001', 1,
                        'STATION-PAY05', 'tx-pay05', 'quote_pay05', 'tariff_pay05', 'LKR', 'Asia/Colombo',
                        'HALF_UP_SCALE_2', 'ISSUED', 'UNSETTLED', '[]', '{}', '{}', 100.00, NOW(), 'tester'
                    )
                    """);

            try (ResultSet row = connection.createStatement().executeQuery("""
                    SELECT payment_status, payment_intent_id, lifecycle_status
                    FROM session_receipts WHERE id = 'receipt_pay05'
                    """)) {
                assertThat(row.next()).isTrue();
                assertThat(row.getString("payment_status")).isEqualTo("UNSETTLED");
                assertThat(row.getString("payment_intent_id")).isNull();
                assertThat(row.getString("lifecycle_status")).isEqualTo("ISSUED");
            }

            boolean rejectedSettled = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO session_receipts (
                            id, organization_id, receipt_number, receipt_sequence, station_id, transaction_id,
                            tariff_version_id, currency, timezone, rounding_policy,
                            lifecycle_status, payment_status, components_json, usage_json, bill_json,
                            total_lkr, issued_at, created_by
                        ) VALUES (
                            'receipt_bad', 'org_voltgrid_default', 'VG-R-TEST-2026-000002', 2,
                            'STATION-PAY05', 'tx-bad', 'tariff_pay05', 'LKR', 'Asia/Colombo',
                            'HALF_UP_SCALE_2', 'ISSUED', 'SETTLED', '[]', '{}', '{}', 100.00, NOW(), 'tester'
                        )
                        """);
            } catch (Exception error) {
                rejectedSettled = true;
            }
            assertThat(rejectedSettled).isTrue();

            boolean rejectedDuplicateFinal = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO session_receipts (
                            id, organization_id, receipt_number, receipt_sequence, station_id, transaction_id,
                            tariff_version_id, currency, timezone, rounding_policy,
                            lifecycle_status, payment_status, components_json, usage_json, bill_json,
                            total_lkr, issued_at, created_by
                        ) VALUES (
                            'receipt_dup', 'org_voltgrid_default', 'VG-R-TEST-2026-000003', 3,
                            'STATION-PAY05', 'tx-pay05', 'tariff_pay05', 'LKR', 'Asia/Colombo',
                            'HALF_UP_SCALE_2', 'ISSUED', 'UNSETTLED', '[]', '{}', '{}', 100.00, NOW(), 'tester'
                        )
                        """);
            } catch (Exception error) {
                rejectedDuplicateFinal = true;
            }
            assertThat(rejectedDuplicateFinal).isTrue();
        }
    }
}
