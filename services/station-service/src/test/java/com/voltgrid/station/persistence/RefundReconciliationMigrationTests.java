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
class RefundReconciliationMigrationTests {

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
    void createsLedgerRefundAndWebhookTablesWithGuards() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            try (ResultSet tables = connection.getMetaData().getTables(null, "public", "financial_ledger_entries", null)) {
                assertThat(tables.next()).isTrue();
            }
            try (ResultSet tables = connection.getMetaData().getTables(null, "public", "refund_requests", null)) {
                assertThat(tables.next()).isTrue();
            }
            try (ResultSet tables = connection.getMetaData().getTables(null, "public", "provider_webhook_inbox", null)) {
                assertThat(tables.next()).isTrue();
            }

            connection.createStatement().executeUpdate("""
                    INSERT INTO financial_ledger_entries (
                        id, organization_id, entry_group_id, entry_type, amount_lkr, currency,
                        account_code, reference_type, reference_id, idempotency_key, created_by
                    ) VALUES (
                        'le_1', 'org_voltgrid_default', 'lg_1', 'DEBIT', 50.00, 'LKR',
                        'AR_SESSION', 'RECEIPT', 'r1', 'idem-debit', 'tester'
                    )
                    """);

            boolean rejectedZero = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO financial_ledger_entries (
                            id, organization_id, entry_group_id, entry_type, amount_lkr, currency,
                            account_code, reference_type, reference_id, idempotency_key, created_by
                        ) VALUES (
                            'le_bad', 'org_voltgrid_default', 'lg_1', 'CREDIT', 0, 'LKR',
                            'REVENUE', 'RECEIPT', 'r1', 'idem-zero', 'tester'
                        )
                        """);
            } catch (Exception error) {
                rejectedZero = true;
            }
            assertThat(rejectedZero).isTrue();

            connection.createStatement().executeUpdate("""
                    INSERT INTO charging_stations (id, name, status)
                    VALUES ('STATION-PAY06', 'PAY-06', 'ONLINE')
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO tariff_versions (
                        id, organization_id, scope, version, currency, timezone, rounding_policy,
                        effective_from, status, components_json, created_by
                    ) VALUES (
                        'tariff_pay06', 'org_voltgrid_default', 'ORGANIZATION', 1, 'LKR', 'Asia/Colombo',
                        'HALF_UP_SCALE_2', NOW(), 'ACTIVE', '[{"type":"SESSION","unitPriceLkr":"10.00"}]', 't'
                    )
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO session_receipts (
                        id, organization_id, receipt_number, receipt_sequence, station_id, transaction_id,
                        tariff_version_id, currency, timezone, rounding_policy, lifecycle_status,
                        payment_status, components_json, usage_json, bill_json, total_lkr, issued_at, created_by
                    ) VALUES (
                        'receipt_pay06', 'org_voltgrid_default', 'VG-R-T-2026-000001', 1,
                        'STATION-PAY06', 'tx-pay06', 'tariff_pay06', 'LKR', 'Asia/Colombo',
                        'HALF_UP_SCALE_2', 'ISSUED', 'UNSETTLED', '[]', '{}', '{}', 10.00, NOW(), 't'
                    )
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO refund_requests (
                        id, organization_id, receipt_id, station_id, transaction_id, amount_lkr, currency,
                        status, reason_code, provider_payout_status, idempotency_key, created_by
                    ) VALUES (
                        'refund_pay06', 'org_voltgrid_default', 'receipt_pay06', 'STATION-PAY06', 'tx-pay06',
                        5.00, 'LKR', 'APPROVED_LOCAL', 'TEST', 'DISABLED', 'idem-refund', 't'
                    )
                    """);

            try (ResultSet row = connection.createStatement().executeQuery("""
                    SELECT provider_payout_status FROM refund_requests WHERE id = 'refund_pay06'
                    """)) {
                assertThat(row.next()).isTrue();
                assertThat(row.getString("provider_payout_status")).isEqualTo("DISABLED");
            }

            connection.createStatement().executeUpdate("""
                    INSERT INTO provider_webhook_inbox (
                        id, organization_id, provider_code, provider_event_id, event_type,
                        payload_hash, signature_valid, processing_status
                    ) VALUES (
                        'wh_1', 'org_voltgrid_default', 'LOCAL_DISABLED', 'evt-1', 'PAYMENT',
                        'abc', true, 'PROCESSED'
                    )
                    """);

            boolean rejectedDup = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO provider_webhook_inbox (
                            id, organization_id, provider_code, provider_event_id, event_type,
                            payload_hash, signature_valid, processing_status
                        ) VALUES (
                            'wh_2', 'org_voltgrid_default', 'LOCAL_DISABLED', 'evt-1', 'PAYMENT',
                            'def', true, 'RECEIVED'
                        )
                        """);
            } catch (Exception error) {
                rejectedDup = true;
            }
            assertThat(rejectedDup).isTrue();
        }
    }
}
