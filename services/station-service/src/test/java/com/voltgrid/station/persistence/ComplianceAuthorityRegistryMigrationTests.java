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
class ComplianceAuthorityRegistryMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsComplianceAuthorityRegistryAndRejectsInvalidStatus() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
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
