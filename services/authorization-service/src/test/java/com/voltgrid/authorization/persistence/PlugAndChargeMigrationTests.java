package com.voltgrid.authorization.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;

import static org.assertj.core.api.Assertions.assertThat;

class PlugAndChargeMigrationTests {

    @Test
    void createsTableAndRejectsProductionActivation() throws Exception {
        try (PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6")
                .withDatabaseName("voltgrid_authorization")
                .withUsername("voltgrid")
                .withPassword("voltgrid_dev")) {
            postgres.start();

            Flyway.configure()
                    .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                    .locations("classpath:db/migration")
                    .load()
                    .migrate();

            try (Connection connection = DriverManager.getConnection(
                    postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()
            )) {
                connection.createStatement().executeUpdate("""
                        INSERT INTO plug_and_charge_certificates (
                            id, organization_id, kind, subject_identity,
                            fingerprint_sha256, issuer_fingerprint_sha256,
                            not_before, not_after, status, chain_valid, revoked,
                            production_activated, verification_note
                        ) VALUES (
                            'pnc_1', 'org_a', 'CONTRACT', 'emaid:ORG*ABC',
                            'aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa',
                            'bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb',
                            NOW() - INTERVAL '1 hour', NOW() + INTERVAL '1 day',
                            'VERIFIED_SANDBOX', TRUE, FALSE,
                            FALSE, 'sandbox ok'
                        )
                        """);

                boolean rejected = false;
                try {
                    connection.createStatement().executeUpdate("""
                            INSERT INTO plug_and_charge_certificates (
                                id, organization_id, kind, subject_identity,
                                fingerprint_sha256, issuer_fingerprint_sha256,
                                not_before, not_after, status, chain_valid, revoked,
                                production_activated, verification_note
                            ) VALUES (
                                'pnc_bad', 'org_a', 'DEVICE', 'evse-1',
                                'cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc',
                                'bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb',
                                NOW() - INTERVAL '1 hour', NOW() + INTERVAL '1 day',
                                'VERIFIED_SANDBOX', TRUE, FALSE,
                                TRUE, 'must fail'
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
                    assertThat(version.getInt(1)).isGreaterThanOrEqualTo(4);
                }
            }
        }
    }
}
