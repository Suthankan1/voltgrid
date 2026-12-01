package com.voltgrid.authorization.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorizationTokenTenantLifecycleMigrationTests {

    @Test
    void addsTenantColumnsAndRequiresOrganizationOnInsert() throws Exception {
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
                try (ResultSet columns = connection.getMetaData().getColumns(
                        null, "public", "authorization_tokens", "organization_id"
                )) {
                    assertThat(columns.next()).isTrue();
                }

                boolean rejected = false;
                try {
                    connection.createStatement().executeUpdate("""
                            INSERT INTO authorization_tokens
                            (id, token_fingerprint, status, created_at, updated_at, key_version)
                            VALUES ('%s', 'fp-missing-org', 'ACTIVE', NOW(), NOW(), 'v1')
                            """.formatted(UUID.randomUUID()));
                } catch (Exception error) {
                    rejected = true;
                }
                assertThat(rejected).isTrue();

                connection.createStatement().executeUpdate("""
                        INSERT INTO authorization_tokens
                        (id, token_fingerprint, status, organization_id, created_at, updated_at, key_version, token_suffix)
                        VALUES ('%s', 'fp-with-org', 'ACTIVE', 'org_ceylon', NOW(), NOW(), 'v1', 'ORG1')
                        """.formatted(UUID.randomUUID()));

                try (ResultSet row = connection.createStatement().executeQuery("""
                        SELECT organization_id, token_suffix, assigned_user_id
                        FROM authorization_tokens WHERE token_fingerprint = 'fp-with-org'
                        """)) {
                    assertThat(row.next()).isTrue();
                    assertThat(row.getString("organization_id")).isEqualTo("org_ceylon");
                    assertThat(row.getString("token_suffix")).isEqualTo("ORG1");
                    assertThat(row.getObject("assigned_user_id")).isNull();
                }
            }
        }
    }
}
