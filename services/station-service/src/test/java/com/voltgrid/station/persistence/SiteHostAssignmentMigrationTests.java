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
class SiteHostAssignmentMigrationTests {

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
    void createsAssignmentTableWithActiveRevokeConsistency() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO sites (id, organization_id, name, status)
                    VALUES ('site_host_01', 'org_voltgrid_default', 'Host Pilot Site', 'ACTIVE')
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO site_host_assignments (
                        id, organization_id, site_id, user_id, status,
                        assigned_at, revoked_at, assigned_by
                    ) VALUES (
                        'sha_host_01', 'org_voltgrid_default', 'site_host_01', 'host-user-1',
                        'ACTIVE', NOW(), NULL, 'org-admin-1'
                    )
                    """);

            try (ResultSet row = connection.createStatement().executeQuery("""
                    SELECT status, revoked_at IS NULL AS revoke_null
                    FROM site_host_assignments WHERE id = 'sha_host_01'
                    """)) {
                assertThat(row.next()).isTrue();
                assertThat(row.getString("status")).isEqualTo("ACTIVE");
                assertThat(row.getBoolean("revoke_null")).isTrue();
            }

            boolean rejectedActiveWithRevokedAt = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO site_host_assignments (
                            id, organization_id, site_id, user_id, status,
                            assigned_at, revoked_at, assigned_by
                        ) VALUES (
                            'sha_bad_active', 'org_voltgrid_default', 'site_host_01', 'host-user-2',
                            'ACTIVE', NOW(), NOW(), 'org-admin-1'
                        )
                        """);
            } catch (Exception error) {
                rejectedActiveWithRevokedAt = true;
            }
            assertThat(rejectedActiveWithRevokedAt).isTrue();

            boolean rejectedDuplicate = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO site_host_assignments (
                            id, organization_id, site_id, user_id, status,
                            assigned_at, revoked_at, assigned_by
                        ) VALUES (
                            'sha_dup', 'org_voltgrid_default', 'site_host_01', 'host-user-1',
                            'ACTIVE', NOW(), NULL, 'org-admin-1'
                        )
                        """);
            } catch (Exception error) {
                rejectedDuplicate = true;
            }
            assertThat(rejectedDuplicate).isTrue();

            try (ResultSet version = connection.createStatement().executeQuery(
                    "SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1"
            )) {
                assertThat(version.next()).isTrue();
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(34);
            }
        }
    }
}
