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
class LankaQrMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsTableAndRejectsLiveCapture() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO lankaqr_payment_intents (
                        id, organization_id, order_reference, session_or_order_id, amount_lkr,
                        expires_at, status, live_capture_authorized, disclosure_note
                    ) VALUES (
                        'lqr_1', 'org_voltgrid_default', 'ord-1', 'sess-1', 250.00,
                        NOW() + INTERVAL '15 minute', 'CREATED_SANDBOX', FALSE, 'sandbox'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO lankaqr_payment_intents (
                            id, organization_id, order_reference, session_or_order_id, amount_lkr,
                            expires_at, status, live_capture_authorized, disclosure_note
                        ) VALUES (
                            'lqr_bad', 'org_voltgrid_default', 'ord-2', 'sess-2', 10.00,
                            NOW() + INTERVAL '15 minute', 'CREATED_SANDBOX', TRUE, 'must fail'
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(54);
            }
        }
    }
}
