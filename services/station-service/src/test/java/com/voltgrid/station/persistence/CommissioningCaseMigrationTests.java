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
class CommissioningCaseMigrationTests {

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
    void createsVersionedCasesAndImmutableEvidenceUniqueness() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO sites (id, organization_id, name, status)
                    VALUES ('site_commission_01', 'org_voltgrid_default', 'Commission Site', 'ACTIVE')
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO commissioning_cases (
                        id, organization_id, site_id, case_key, version, status,
                        checklist_version, technician_user_id
                    ) VALUES (
                        'cc_v1', 'org_voltgrid_default', 'site_commission_01', 'site-commissioning',
                        1, 'REJECTED', 'host-02-checklist-v1', 'tech-1'
                    )
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO commissioning_cases (
                        id, organization_id, site_id, case_key, version, status,
                        checklist_version, technician_user_id
                    ) VALUES (
                        'cc_v2', 'org_voltgrid_default', 'site_commission_01', 'site-commissioning',
                        2, 'DRAFT', 'host-02-checklist-v1', 'tech-1'
                    )
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO commissioning_evidence (
                        id, case_id, evidence_type, reference_uri, recorded_by, recorded_at
                    ) VALUES (
                        'cev_1', 'cc_v2', 'SITE_SURVEY', 'ref://survey', 'tech-1', NOW()
                    )
                    """);

            boolean rejectedDuplicateEvidence = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO commissioning_evidence (
                            id, case_id, evidence_type, reference_uri, recorded_by, recorded_at
                        ) VALUES (
                            'cev_dup', 'cc_v2', 'SITE_SURVEY', 'ref://survey2', 'tech-1', NOW()
                        )
                        """);
            } catch (Exception error) {
                rejectedDuplicateEvidence = true;
            }
            assertThat(rejectedDuplicateEvidence).isTrue();

            boolean rejectedDuplicateVersion = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO commissioning_cases (
                            id, organization_id, site_id, case_key, version, status, checklist_version
                        ) VALUES (
                            'cc_dup', 'org_voltgrid_default', 'site_commission_01', 'site-commissioning',
                            2, 'DRAFT', 'host-02-checklist-v1'
                        )
                        """);
            } catch (Exception error) {
                rejectedDuplicateVersion = true;
            }
            assertThat(rejectedDuplicateVersion).isTrue();

            try (ResultSet version = connection.createStatement().executeQuery(
                    "SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1"
            )) {
                assertThat(version.next()).isTrue();
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(35);
            }
        }
    }
}
