package com.voltgrid.station.application;

import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * ENG-201-07: prove registration + later related SUCCESS audit share one transaction —
 * a forced later-write failure rolls back the station row; retry then succeeds cleanly.
 */
@SpringBootTest(properties = {
        "voltgrid.security.require-auth=false",
        "voltgrid.station.command-dispatch.recovery-enabled=false",
        "voltgrid.kafka.outbox.relay-enabled=false"
})
@Import(PostgresTestConfiguration.class)
class StationRegistrationTransactionIntegrationTests {

    private static final String ROLLBACK_CONSTRAINT = "chk_test_reject_registration_audit";

    @Autowired
    private StationRegistrationService registrationService;

    @Autowired
    private AdministrativeAuditService auditService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private String organizationId;
    private String rollbackStationId;
    private String commitStationId;

    @BeforeEach
    void cleanAndSeed() {
        jdbcTemplate.execute(
                "ALTER TABLE administrative_audit_events DROP CONSTRAINT IF EXISTS "
                        + ROLLBACK_CONSTRAINT
        );

        // Audit table is append-only — use unique station IDs per run instead of DELETE.
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        rollbackStationId = "REG-TX-RB-" + suffix;
        commitStationId = "REG-TX-OK-" + suffix;

        organizationId = "org-reg-tx-" + UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO organizations (id, name) VALUES (?, 'Registration TX org')",
                organizationId
        );
    }

    @Test
    void shouldRollbackStationWhenLaterAuditWriteFails() {
        jdbcTemplate.execute(
                "ALTER TABLE administrative_audit_events ADD CONSTRAINT "
                        + ROLLBACK_CONSTRAINT
                        + " CHECK (resource_id <> '" + rollbackStationId + "')"
        );

        var tx = new TransactionTemplate(transactionManager);
        try {
            assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
                registrationService.register(
                        rollbackStationId,
                        "Rollback Station",
                        organizationId,
                        null
                );
                // Mirrors GraphQL registerStation: station insert then SUCCESS audit.
                auditService.recordEvent(
                        "STATION_REGISTERED",
                        "tester",
                        "USER",
                        organizationId,
                        "STATION",
                        rollbackStationId,
                        "REGISTER",
                        "SUCCESS",
                        null,
                        AdministrativeAuditService.metadata(Map.of("stationId", rollbackStationId))
                );
            })).isInstanceOf(RuntimeException.class);

            assertThat(stationCount(rollbackStationId)).isZero();
            assertThat(auditCount(rollbackStationId)).isZero();
        } finally {
            jdbcTemplate.execute(
                    "ALTER TABLE administrative_audit_events DROP CONSTRAINT IF EXISTS "
                            + ROLLBACK_CONSTRAINT
            );
        }
    }

    @Test
    void shouldRetrySuccessfullyAfterRolledBackPartialRegistration() {
        jdbcTemplate.execute(
                "ALTER TABLE administrative_audit_events ADD CONSTRAINT "
                        + ROLLBACK_CONSTRAINT
                        + " CHECK (resource_id <> '" + commitStationId + "')"
        );

        var tx = new TransactionTemplate(transactionManager);
        try {
            assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
                registrationService.register(
                        commitStationId,
                        "Commit Station",
                        organizationId,
                        null
                );
                auditService.recordEvent(
                        "STATION_REGISTERED",
                        "tester",
                        "USER",
                        organizationId,
                        "STATION",
                        commitStationId,
                        "REGISTER",
                        "SUCCESS",
                        null,
                        AdministrativeAuditService.metadata(Map.of("stationId", commitStationId))
                );
            })).isInstanceOf(RuntimeException.class);

            assertThat(stationCount(commitStationId)).isZero();
            assertThat(auditCount(commitStationId)).isZero();
        } finally {
            jdbcTemplate.execute(
                    "ALTER TABLE administrative_audit_events DROP CONSTRAINT IF EXISTS "
                            + ROLLBACK_CONSTRAINT
            );
        }

        tx.executeWithoutResult(status -> {
            var station = registrationService.register(
                    commitStationId,
                    "Commit Station",
                    organizationId,
                    null
            );
            assertThat(station.id()).isEqualTo(commitStationId);
            auditService.recordEvent(
                    "STATION_REGISTERED",
                    "tester",
                    "USER",
                    organizationId,
                    "STATION",
                    commitStationId,
                    "REGISTER",
                    "SUCCESS",
                    null,
                    AdministrativeAuditService.metadata(Map.of("stationId", commitStationId))
            );
        });

        assertThat(stationCount(commitStationId)).isEqualTo(1L);
        assertThat(auditCount(commitStationId)).isEqualTo(1L);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM charging_stations WHERE id = ?",
                String.class,
                commitStationId
        )).isEqualTo("OFFLINE");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT organization_id FROM charging_stations WHERE id = ?",
                String.class,
                commitStationId
        )).isEqualTo(organizationId);
    }

    private long stationCount(String stationId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM charging_stations WHERE id = ?",
                Long.class,
                stationId
        );
        return count == null ? 0L : count;
    }

    private long auditCount(String stationId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM administrative_audit_events WHERE resource_id = ?",
                Long.class,
                stationId
        );
        return count == null ? 0L : count;
    }
}
