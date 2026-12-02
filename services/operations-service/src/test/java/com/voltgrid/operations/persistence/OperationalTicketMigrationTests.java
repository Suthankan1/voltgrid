package com.voltgrid.operations.persistence;

import com.voltgrid.operations.TestPostgresCluster;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
class OperationalTicketMigrationTests {

    @Test
    void startsAtOneOnAnEmptyDatabase() {
        var jdbc = new JdbcTemplate(new DriverManagerDataSource(
                TestPostgresCluster.createMigratedDatabase(), TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        ));
        assertThat(jdbc.queryForObject("SELECT nextval('operational_ticket_reference_seq')", Long.class))
                .isEqualTo(1L);
    }

    @Test
    void upgradeSeedsAboveLegacyReferencesAndGrantsOnlySequenceUsage() {
        try (var postgres = new PostgreSQLContainer("postgres:18.6")) {
            postgres.start();
            var dataSource = new DriverManagerDataSource(
                    postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
            var jdbc = new JdbcTemplate(dataSource);
            Flyway.configure().dataSource(dataSource).target("12").load().migrate();
            jdbc.execute("CREATE ROLE voltgrid_operations_runtime");
            insertLegacyTicket(jdbc, "legacy-a", "org-a", "VG-T-ORGA-000041");
            insertLegacyTicket(jdbc, "legacy-b", "org-b", "VG-T-ORGB-1234567");
            insertLegacyTicket(jdbc, "legacy-c", "!!", "VG-T--1234568");
            insertLegacyTicket(jdbc, "imported", "org-a", "VG-T-ORGA-9999999999999999999");

            var flyway = Flyway.configure().dataSource(dataSource).target("13").load();
            assertThat(flyway.migrate().migrationsExecuted).isEqualTo(1);
            flyway.validate();

            assertThat(jdbc.queryForList("SELECT reference_code FROM operational_tickets", String.class))
                    .containsExactlyInAnyOrder("VG-T-ORGA-000041", "VG-T-ORGB-1234567",
                            "VG-T--1234568", "VG-T-ORGA-9999999999999999999");
            assertThat(jdbc.queryForObject("SELECT nextval('operational_ticket_reference_seq')", Long.class))
                    .isEqualTo(1234569L);
            assertThat(jdbc.queryForObject("""
                    SELECT has_sequence_privilege('voltgrid_operations_runtime',
                        'operational_ticket_reference_seq', 'USAGE')
                    """, Boolean.class)).isTrue();
            assertThat(jdbc.queryForObject("""
                    SELECT has_sequence_privilege('voltgrid_operations_runtime',
                        'operational_ticket_reference_seq', 'UPDATE')
                    """, Boolean.class)).isFalse();
        }
    }

    private static void insertLegacyTicket(JdbcTemplate jdbc, String id, String org, String reference) {
        jdbc.update("""
                INSERT INTO operational_tickets (
                    id, organization_id, reference_code, source, severity, status,
                    subject, owner_subject_id, idempotency_key, created_at, updated_at
                ) VALUES (?, ?, ?, 'CUSTOMER_COMPLAINT', 'MEDIUM', 'OPEN', 'Complaint', 'owner', ?, NOW(), NOW())
                """, id, org, reference, id);
    }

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
