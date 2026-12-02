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
class SiteGeospatialMetadataMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void keepsNewSitesUnknownAndRejectsPartialCoordinates() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO organizations (id, name, status)
                    VALUES ('org_core02_geo', 'CORE-02 Geo Org', 'ACTIVE')
                    ON CONFLICT (id) DO NOTHING
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO sites (id, organization_id, name, status)
                    VALUES ('site_core02_geo', 'org_core02_geo', 'Unknown Location Site', 'ACTIVE')
                    """);

            try (ResultSet row = connection.createStatement().executeQuery("""
                    SELECT latitude, longitude, accessibility_status, metadata_version
                    FROM sites
                    WHERE id = 'site_core02_geo'
                    """)) {
                assertThat(row.next()).isTrue();
                assertThat(row.getObject("latitude")).isNull();
                assertThat(row.getObject("longitude")).isNull();
                assertThat(row.getString("accessibility_status")).isEqualTo("UNKNOWN");
                assertThat(row.getInt("metadata_version")).isEqualTo(1);
            }

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        UPDATE sites
                        SET latitude = 6.9
                        WHERE id = 'site_core02_geo'
                        """);
            } catch (Exception error) {
                rejected = true;
            }
            assertThat(rejected).isTrue();
        }
    }
}
