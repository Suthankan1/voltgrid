package com.voltgrid.operations.persistence;

import com.voltgrid.operations.TestPostgresCluster;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
class FraudRiskMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsFraudTablesAndEnforcesUniqueOperationRef() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO fraud_risk_rules (
                        id, organization_id, rule_key, version, signal_type, explanation_template, status
                    ) VALUES (
                        'frr_1', 'org_a', 'duplicate_start', 1, 'DUPLICATE_START',
                        'Duplicate start for {subjectId}', 'ACTIVE'
                    )
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO fraud_risk_flags (
                        id, organization_id, rule_id, signal_type, subject_type, subject_id,
                        operation_ref, explanation, evidence_redacted, review_status
                    ) VALUES (
                        'frf_1', 'org_a', 'frr_1', 'DUPLICATE_START', 'SESSION', 'sess-1',
                        'op-1', 'flagged', '{}', 'QUEUED'
                    )
                    """);

            boolean rejectedDup = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO fraud_risk_flags (
                            id, organization_id, rule_id, signal_type, subject_type, subject_id,
                            operation_ref, explanation, evidence_redacted, review_status
                        ) VALUES (
                            'frf_dup', 'org_a', 'frr_1', 'DUPLICATE_START', 'SESSION', 'sess-2',
                            'op-1', 'flagged', '{}', 'QUEUED'
                        )
                        """);
            } catch (Exception error) {
                rejectedDup = true;
            }
            assertThat(rejectedDup).isTrue();

            try (ResultSet version = connection.createStatement().executeQuery(
                    "SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1"
            )) {
                assertThat(version.next()).isTrue();
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(10);
            }
        }
    }
}
