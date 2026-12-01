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
class SiteGeospatialMetadataMigrationTests {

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
    void keepsNewSitesUnknownAndRejectsPartialCoordinates() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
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
