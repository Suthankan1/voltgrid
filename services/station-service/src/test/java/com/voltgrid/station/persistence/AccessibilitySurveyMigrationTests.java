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
class AccessibilitySurveyMigrationTests {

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
    void createsSurveyTableAndRejectsInferredValues() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO sites (id, organization_id, name, status, created_at)
                    VALUES ('site_a11y_test', 'org_voltgrid_default', 'A11y Survey Site', 'ACTIVE', NOW())
                    ON CONFLICT (id) DO NOTHING
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO site_accessibility_surveys (
                        id, organization_id, site_id, survey_at, source, surveyed_by,
                        wheelchair_access, accessible_parking, connector_reach,
                        approach_path, lighting, assistance_available, status
                    ) VALUES (
                        'a11y_1', 'org_voltgrid_default', 'site_a11y_test', NOW(), 'field-survey', 'surveyor',
                        'UNKNOWN', 'VERIFIED_YES', 'UNKNOWN',
                        'UNKNOWN', 'UNKNOWN', 'UNKNOWN', 'ACTIVE'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO site_accessibility_surveys (
                            id, organization_id, site_id, survey_at, source, surveyed_by,
                            wheelchair_access, status
                        ) VALUES (
                            'a11y_bad', 'org_voltgrid_default', 'site_a11y_test', NOW(), 'photo-guess', 'bot',
                            'INFERRED_YES', 'ACTIVE'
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(42);
            }
        }
    }
}
