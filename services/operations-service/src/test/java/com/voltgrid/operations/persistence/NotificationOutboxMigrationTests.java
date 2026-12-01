package com.voltgrid.operations.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationOutboxMigrationTests {

    @Test
    void createsNotificationTablesAndRejectsUnknownStatus() {
        try (var postgres = new PostgreSQLContainer("postgres:18.6")) {
            postgres.start();
            Flyway.configure()
                    .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                    .locations("classpath:db/migration")
                    .load()
                    .migrate();

            var jdbc = new JdbcTemplate(new DriverManagerDataSource(
                    postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()
            ));

            Integer tables = jdbc.queryForObject("""
                    SELECT COUNT(*) FROM information_schema.tables
                    WHERE table_schema = 'public'
                      AND table_name IN ('notification_preferences', 'notification_outbox')
                    """, Integer.class);
            assertThat(tables).isEqualTo(2);

            jdbc.update("""
                    INSERT INTO notification_outbox (
                        id, organization_id, recipient_subject_id, channel, event_type, idempotency_key,
                        locale, template_key, payload_redacted, status, attempt_count, created_at, updated_at
                    ) VALUES (
                        'ntf_1', 'org_voltgrid_default', 'driver-1', 'EMAIL', 'SUPPORT_UPDATE', 'idem-1',
                        'en', 'notify.support', '{}', 'QUEUED', 0, NOW(), NOW()
                    )
                    """);

            boolean rejected = false;
            try {
                jdbc.update("""
                        INSERT INTO notification_outbox (
                            id, organization_id, recipient_subject_id, channel, event_type, idempotency_key,
                            locale, template_key, payload_redacted, status, attempt_count, created_at, updated_at
                        ) VALUES (
                            'ntf_bad', 'org_voltgrid_default', 'driver-1', 'EMAIL', 'SUPPORT_UPDATE', 'idem-2',
                            'en', 'notify.support', '{}', 'DELIVERED_PROVIDER', 0, NOW(), NOW()
                        )
                        """);
            } catch (Exception error) {
                rejected = true;
            }
            assertThat(rejected).isTrue();
        }
    }
}
