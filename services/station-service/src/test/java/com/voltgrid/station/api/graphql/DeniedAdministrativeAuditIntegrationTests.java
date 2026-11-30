package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.security.AdministrativeAuditService;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "voltgrid.security.require-auth=false",
        "voltgrid.station.command-dispatch.recovery-enabled=false"
})
@Import(PostgresTestConfiguration.class)
class DeniedAdministrativeAuditIntegrationTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private AdministrativeAuditService auditService;

    private HttpGraphQlTester graphQlTester;
    private String organization;

    @BeforeEach
    void setUp() {
        organization = "deny-audit-" + UUID.randomUUID();
        jdbc.update("INSERT INTO organizations (id, name) VALUES (?, 'Denied audit org')", organization);
        jdbc.update("""
                INSERT INTO organization_memberships (id, organization_id, user_id, user_email, role)
                VALUES (?, ?, 'sole-owner', 'sole-owner@example.test', 'ORG_OWNER')
                """, UUID.randomUUID().toString(), organization);

        var client = MockMvcWebTestClient.bindToApplicationContext(webApplicationContext)
                .configureClient()
                .baseUrl("/graphql")
                .build();
        graphQlTester = HttpGraphQlTester.create(client);
        SecurityContext.set(new AuthenticatedUser("sole-owner", "sole-owner@example.test", Set.of(), organization));
    }

    @AfterEach
    void clearIdentity() {
        SecurityContext.clear();
    }

    @Test
    void graphqlDenialPersistsDeniedAuditAndLeavesMembershipUnchanged() {
        graphQlTester.document("""
                mutation($organizationId: ID!, $userId: String!) {
                    revokeMember(organizationId: $organizationId, userId: $userId)
                }
                """)
                .variable("organizationId", organization)
                .variable("userId", "sole-owner")
                .execute()
                .errors()
                .satisfy(errors -> {
                    assertThat(errors).isNotEmpty();
                    assertThat(errors.getFirst().getMessage()).contains("retain an active owner");
                });

        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM organization_memberships
                WHERE organization_id = ? AND user_id = 'sole-owner' AND status = 'ACTIVE'
                """, Integer.class, organization)).isEqualTo(1);

        List<Map<String, Object>> denied = jdbc.queryForList("""
                SELECT event_type, outcome, action, resource_type, actor_id, metadata
                FROM administrative_audit_events
                WHERE organization_id = ?
                ORDER BY created_at
                """, organization);

        assertThat(denied).hasSize(1);
        assertThat(denied.getFirst().get("event_type")).isEqualTo("MEMBERSHIP_DENIED");
        assertThat(denied.getFirst().get("outcome")).isEqualTo("DENIED");
        assertThat(denied.getFirst().get("action")).isEqualTo("PROTECT_OWNER");
        assertThat(denied.getFirst().get("resource_type")).isEqualTo("MEMBERSHIP");
        assertThat(denied.getFirst().get("actor_id")).isEqualTo("sole-owner");
        assertThat(String.valueOf(denied.getFirst().get("metadata"))).contains("retain an active owner");
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM administrative_audit_events
                WHERE organization_id = ? AND outcome = 'SUCCESS'
                """, Integer.class, organization)).isZero();
    }

    @Test
    void deniedAuditSurvivesOuterTransactionRollback() {
        var transactions = new TransactionTemplate(transactionManager);
        try {
            transactions.execute(status -> {
                auditService.recordDeniedEvent(
                        "ACCESS_DENIED",
                        "sole-owner",
                        "USER",
                        organization,
                        "ORGANIZATION",
                        organization,
                        "AUTHORIZE",
                        "rolled-back outer transaction",
                        null
                );
                throw new RuntimeException("force outer rollback");
            });
        } catch (RuntimeException ignored) {
            // Expected: the outer transaction rolls back while REQUIRES_NEW denied audit remains.
        }

        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM administrative_audit_events
                WHERE organization_id = ? AND outcome = 'DENIED' AND metadata LIKE ?
                """, Integer.class, organization, "%rolled-back outer transaction%")).isEqualTo(1);
    }
}
