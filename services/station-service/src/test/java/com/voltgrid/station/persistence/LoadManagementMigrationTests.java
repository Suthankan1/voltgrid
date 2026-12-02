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
class LoadManagementMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsLoadTablesAndRejectsNonPositiveLimit() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO sites (id, organization_id, name, status, created_at)
                    VALUES ('site_load_1', 'org_voltgrid_default', 'Load Site', 'ACTIVE', NOW())
                    ON CONFLICT (id) DO NOTHING
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO site_import_limits (
                        id, organization_id, site_id, version, limit_amps, phase_count,
                        source, approved_by, effective_from, status
                    ) VALUES (
                        'sil_1', 'org_voltgrid_default', 'site_load_1', 1, 100, 3,
                        'survey', 'ee', NOW(), 'ACTIVE'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO site_import_limits (
                            id, organization_id, site_id, version, limit_amps, phase_count,
                            source, approved_by, effective_from, status
                        ) VALUES (
                            'sil_bad', 'org_voltgrid_default', 'site_load_1', 2, 0, 3,
                            'survey', 'ee', NOW(), 'ACTIVE'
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(43);
            }
        }
    }
}
