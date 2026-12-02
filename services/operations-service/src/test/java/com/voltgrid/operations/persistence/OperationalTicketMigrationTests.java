package com.voltgrid.operations.persistence;

import com.voltgrid.operations.TestPostgresCluster;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
class OperationalTicketMigrationTests {

    @Test
    void createsTicketTablesAndRejectsOfflineInferenceIsAppPolicyNotDb() {
        String jdbcUrl = TestPostgresCluster.createMigratedDatabase();
        var jdbc = new JdbcTemplate(new DriverManagerDataSource(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        ));

        Integer tables = jdbc.queryForObject("""
                SELECT COUNT(*) FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN ('operational_tickets', 'operational_ticket_transitions')
                """, Integer.class);
        assertThat(tables).isEqualTo(2);

        jdbc.update("""
                INSERT INTO operational_tickets (
                    id, organization_id, reference_code, source, severity, status,
                    subject, owner_subject_id, idempotency_key, version, created_at, updated_at
                ) VALUES (
                    'tkt_1', 'org_voltgrid_default', 'VG-T-TEST-000001', 'CUSTOMER_COMPLAINT', 'MEDIUM', 'OPEN',
                    'Complaint intake', 'owner-1', 'idem-1', 0, NOW(), NOW()
                )
                """);

        String status = jdbc.queryForObject(
                "SELECT status FROM operational_tickets WHERE id = 'tkt_1'", String.class
        );
        assertThat(status).isEqualTo("OPEN");

        boolean rejectedBadSource = false;
        try {
            jdbc.update("""
                    INSERT INTO operational_tickets (
                        id, organization_id, reference_code, source, severity, status,
                        subject, owner_subject_id, idempotency_key, version, created_at, updated_at
                    ) VALUES (
                        'tkt_bad', 'org_voltgrid_default', 'VG-T-TEST-000002', 'PARTNER_OCPI', 'LOW', 'OPEN',
                        'Partner', 'owner-1', 'idem-2', 0, NOW(), NOW()
                    )
                    """);
        } catch (Exception error) {
            rejectedBadSource = true;
        }
        assertThat(rejectedBadSource).isTrue();
    }
}
