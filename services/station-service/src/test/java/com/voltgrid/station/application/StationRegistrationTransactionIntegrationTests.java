package com.voltgrid.station.application;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.MockMvcWebTestClient;
import org.springframework.web.context.WebApplicationContext;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ENG-201-07: exercise the production {@code StationGraphQlController.registerStation}
 * {@code @Transactional} boundary — a forced later SUCCESS-audit failure must roll back
 * the station insert; retry after clearing the fault succeeds without partial leftovers.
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
    private WebApplicationContext webApplicationContext;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private HttpGraphQlTester graphQlTester;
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
        jdbcTemplate.update(
                """
                INSERT INTO organization_memberships (id, organization_id, user_id, user_email, role)
                VALUES (?, ?, 'reg-tx-owner', 'reg-tx-owner@example.test', 'ORG_OWNER')
                """,
                UUID.randomUUID().toString(),
                organizationId
        );

        var client = MockMvcWebTestClient.bindToApplicationContext(webApplicationContext)
                .configureClient()
                .baseUrl("/graphql")
                .build();
        graphQlTester = HttpGraphQlTester.create(client);
        SecurityContext.set(new AuthenticatedUser(
                "reg-tx-owner",
                "reg-tx-owner@example.test",
                Set.of(),
                organizationId
        ));
    }

    @AfterEach
    void clearIdentity() {
        SecurityContext.clear();
        jdbcTemplate.execute(
                "ALTER TABLE administrative_audit_events DROP CONSTRAINT IF EXISTS "
                        + ROLLBACK_CONSTRAINT
        );
    }

    @Test
    void shouldRollbackStationWhenLaterAuditWriteFails() {
        jdbcTemplate.execute(
                "ALTER TABLE administrative_audit_events ADD CONSTRAINT "
                        + ROLLBACK_CONSTRAINT
                        + " CHECK (resource_id <> '" + rollbackStationId + "')"
        );

        graphQlTester.document("""
                        mutation($id: ID!, $name: String!, $organizationId: ID!) {
                            registerStation(input: {
                                id: $id
                                name: $name
                                organizationId: $organizationId
                            }) {
                                id
                                status
                            }
                        }
                        """)
                .variable("id", rollbackStationId)
                .variable("name", "Rollback Station")
                .variable("organizationId", organizationId)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        assertThat(stationCount(rollbackStationId)).isZero();
        assertThat(auditCount(rollbackStationId)).isZero();
    }

    @Test
    void shouldRetrySuccessfullyAfterRolledBackPartialRegistration() {
        jdbcTemplate.execute(
                "ALTER TABLE administrative_audit_events ADD CONSTRAINT "
                        + ROLLBACK_CONSTRAINT
                        + " CHECK (resource_id <> '" + commitStationId + "')"
        );

        graphQlTester.document("""
                        mutation($id: ID!, $name: String!, $organizationId: ID!) {
                            registerStation(input: {
                                id: $id
                                name: $name
                                organizationId: $organizationId
                            }) {
                                id
                                status
                            }
                        }
                        """)
                .variable("id", commitStationId)
                .variable("name", "Commit Station")
                .variable("organizationId", organizationId)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        assertThat(stationCount(commitStationId)).isZero();
        assertThat(auditCount(commitStationId)).isZero();

        jdbcTemplate.execute(
                "ALTER TABLE administrative_audit_events DROP CONSTRAINT IF EXISTS "
                        + ROLLBACK_CONSTRAINT
        );

        graphQlTester.document("""
                        mutation($id: ID!, $name: String!, $organizationId: ID!) {
                            registerStation(input: {
                                id: $id
                                name: $name
                                organizationId: $organizationId
                            }) {
                                id
                                status
                                organizationId
                            }
                        }
                        """)
                .variable("id", commitStationId)
                .variable("name", "Commit Station")
                .variable("organizationId", organizationId)
                .execute()
                .path("registerStation.id").entity(String.class).isEqualTo(commitStationId)
                .path("registerStation.status").entity(String.class).isEqualTo("OFFLINE")
                .path("registerStation.organizationId").entity(String.class).isEqualTo(organizationId);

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
        assertThat(jdbcTemplate.queryForObject(
                """
                SELECT outcome FROM administrative_audit_events
                WHERE resource_id = ? AND event_type = 'STATION_REGISTERED'
                """,
                String.class,
                commitStationId
        )).isEqualTo("SUCCESS");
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
