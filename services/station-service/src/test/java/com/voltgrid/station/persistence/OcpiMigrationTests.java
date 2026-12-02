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
class OcpiMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsTableAndRejectsLiveSync() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO ocpi_credential_handshakes (
                        id, organization_id, role, partner_party_id, target_version,
                        compat_221_requested, token_a_fingerprint_sha256, modules_advertised,
                        modules_live_enabled, status, live_sync_authorized, note
                    ) VALUES (
                        'ocpi_1', 'org_voltgrid_default', 'CPO', 'NL*AVA', '2.3',
                        TRUE, 'aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa',
                        'credentials,versions', '', 'SANDBOX_NEGOTIATED', FALSE, 'sandbox'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO ocpi_credential_handshakes (
                            id, organization_id, role, partner_party_id, target_version,
                            compat_221_requested, token_a_fingerprint_sha256, modules_advertised,
                            modules_live_enabled, status, live_sync_authorized, note
                        ) VALUES (
                            'ocpi_bad', 'org_voltgrid_default', 'EMSP', 'LK*VGD', '2.3',
                            FALSE, 'bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb',
                            'locations', '', 'SANDBOX_NEGOTIATED', TRUE, 'must fail'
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(51);
            }
        }
    }
}
