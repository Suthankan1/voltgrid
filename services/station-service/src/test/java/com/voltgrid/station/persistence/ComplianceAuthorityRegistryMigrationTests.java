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
class ComplianceAuthorityRegistryMigrationTests {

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
    void createsComplianceAuthorityRegistryAndRejectsInvalidStatus() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            try (ResultSet tables = connection.getMetaData().getTables(null, "public", "compliance_authority_records", null)) {
                assertThat(tables.next()).isTrue();
            }

            connection.createStatement().executeUpdate("""
                    INSERT INTO compliance_authority_records (
                        id, organization_id, authority_type, issuer, evidence_reference,
                        legal_source_id, effective_from, review_status, version
                    ) VALUES (
                        'cmp_test_1', 'org_voltgrid_default', 'CPO_AUTHORITY', 'Synthetic Issuer',
                        'evidence://cmp_test_1', 'src_pucsl_emsp_2026', NOW(), 'ACTIVE', 1
                    )
                    """);

            try (ResultSet rows = connection.createStatement().executeQuery(
                    "SELECT review_status FROM compliance_authority_records WHERE id = 'cmp_test_1'"
            )) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString(1)).isEqualTo("ACTIVE");
            }

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO compliance_authority_records (
                            id, organization_id, authority_type, issuer, evidence_reference,
                            legal_source_id, effective_from, review_status, version
                        ) VALUES (
                            'cmp_test_bad', 'org_voltgrid_default', 'CPO_AUTHORITY', 'Synthetic Issuer',
                            'evidence://bad', 'src_pucsl_emsp_2026', NOW(), 'APPROVED', 2
                        )
                        """);
            } catch (Exception error) {
                rejected = true;
            }
            assertThat(rejected).isTrue();
        }
    }
}
