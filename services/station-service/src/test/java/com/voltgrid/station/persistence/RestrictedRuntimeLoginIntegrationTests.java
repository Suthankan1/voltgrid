package com.voltgrid.station.persistence;

import com.voltgrid.station.application.StationRemoteStartIdAllocator;
import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationJpaRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Boots Station Service with a real PostgreSQL LOGIN that inherits
 * {@code voltgrid_station_runtime}, while Flyway uses a separate migration owner.
 * This is not a {@code SET ROLE} fixture.
 */
@SpringBootTest(properties = {
        "voltgrid.security.require-auth=false",
        "voltgrid.station.command-dispatch.recovery-enabled=false",
        "voltgrid.station.command-timeout.enabled=false",
        "voltgrid.kafka.outbox.relay-enabled=false"
})
@Testcontainers
class RestrictedRuntimeLoginIntegrationTests {

    private static final String MIGRATOR = "station_migrator_runtime_login";
    private static final String MIGRATOR_PASSWORD = UUID.randomUUID().toString();
    private static final String RUNTIME_LOGIN = "station_app_runtime_login";
    private static final String RUNTIME_PASSWORD = UUID.randomUUID().toString();

    private static final PostgreSQLContainer<?> POSTGRES;

    static {
        POSTGRES = new PostgreSQLContainer<>("postgres:18.6")
                .withDatabaseName("voltgrid_station");
        POSTGRES.start();
        bootstrapSplitIdentities();
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", () -> RUNTIME_LOGIN);
        registry.add("spring.datasource.password", () -> RUNTIME_PASSWORD);
        registry.add("spring.flyway.user", () -> MIGRATOR);
        registry.add("spring.flyway.password", () -> MIGRATOR_PASSWORD);
    }

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AdministrativeAuditService auditService;

    @Autowired
    private OrganizationJpaRepository organizations;

    @Autowired
    private ChargingStationJpaRepository stations;

    @Autowired
    private StationRemoteStartIdAllocator remoteStartIds;

    @BeforeEach
    void requireRuntimeSessionUser() {
        assertThat(jdbc.queryForObject("SELECT current_user", String.class)).isEqualTo(RUNTIME_LOGIN);
        assertThat(jdbc.queryForObject(
                "SELECT pg_has_role(current_user, 'voltgrid_station_runtime', 'MEMBER')",
                Boolean.class)).isTrue();
        assertThat(jdbc.queryForObject("SELECT rolsuper FROM pg_roles WHERE rolname = current_user", Boolean.class))
                .isFalse();
    }

    @Test
    void applicationStartsAndOperatesUnderRestrictedRuntimeLogin() {
        String organizationId = "org-runtime-" + UUID.randomUUID();
        organizations.save(new OrganizationEntity(organizationId, "Runtime login org", "ACTIVE"));

        assertThat(organizations.findById(organizationId)).isPresent();

        var recorded = auditService.recordEvent(
                "STATION_REGISTERED",
                "actor-runtime",
                "USER",
                organizationId,
                "STATION",
                "station-runtime-1",
                "REGISTER",
                "SUCCESS",
                "corr-runtime-1",
                AdministrativeAuditService.metadata(Map.of(
                        "stationId", "station-runtime-1",
                        "token", "should-not-persist"
                ))
        );

        assertThat(recorded.getCorrelationId()).isEqualTo("corr-runtime-1");
        assertThat(recorded.getMetadata()).contains("[REDACTED]");
        assertThat(recorded.getMetadata()).doesNotContain("should-not-persist");

        var page = auditService.findEvents(organizationId, 0, 10);
        assertThat(page.getContent()).extracting(event -> event.getId()).contains(recorded.getId());

        assertThatThrownBy(() -> jdbc.execute(
                "UPDATE administrative_audit_events SET outcome = 'REWRITTEN' WHERE id = '" + recorded.getId() + "'"))
                .rootCause()
                .hasMessageContaining("permission denied");
        assertThatThrownBy(() -> jdbc.execute(
                "DELETE FROM administrative_audit_events WHERE id = '" + recorded.getId() + "'"))
                .rootCause()
                .hasMessageContaining("permission denied");
        assertThatThrownBy(() -> jdbc.execute("TRUNCATE administrative_audit_events"))
                .rootCause()
                .hasMessageContaining("permission denied");

        assertThat(jdbc.queryForObject(
                "SELECT outcome FROM administrative_audit_events WHERE id = ?",
                String.class,
                recorded.getId())).isEqualTo("SUCCESS");

        assertThatThrownBy(() -> jdbc.execute("DELETE FROM flyway_schema_history"))
                .rootCause()
                .hasMessageContaining("permission denied");

        assertThat(jdbc.queryForObject(
                "SELECT has_schema_privilege(current_user, 'public', 'CREATE')",
                Boolean.class)).isFalse();
        assertThatThrownBy(() -> jdbc.execute("CREATE TABLE runtime_ddl_probe (id integer)"))
                .rootCause()
                .hasMessageContaining("permission denied");

        assertThat(stations.count()).isGreaterThanOrEqualTo(0);
    }

    @Test
    void deniedAuditSurvivesAndTenantScopeExcludesForeignOrganization() {
        String homeOrg = "org-home-" + UUID.randomUUID();
        String foreignOrg = "org-foreign-" + UUID.randomUUID();
        organizations.save(new OrganizationEntity(homeOrg, "Home", "ACTIVE"));
        organizations.save(new OrganizationEntity(foreignOrg, "Foreign", "ACTIVE"));

        auditService.recordDeniedEvent(
                "MEMBERSHIP_DENIED",
                "actor-home",
                "USER",
                homeOrg,
                "MEMBERSHIP",
                "user-1",
                "REVOKE",
                "final owner",
                "corr-denied-1"
        );
        auditService.recordEvent(
                "MEMBER_INVITED",
                "actor-foreign",
                "USER",
                foreignOrg,
                "MEMBERSHIP",
                "user-2",
                "INVITE",
                "SUCCESS",
                "corr-foreign-1",
                "{}"
        );

        assertThat(auditService.findEvents(homeOrg, 0, 20).getContent())
                .allMatch(event -> homeOrg.equals(event.getOrganizationId()))
                .noneMatch(event -> foreignOrg.equals(event.getOrganizationId()));
    }

    @Test
    @Transactional
    void runtimeCanAllocateAndAdvanceRemoteStartIdsWithoutDeletePrivilege() {
        String stationId = "station-runtime-" + UUID.randomUUID();
        assertThat(remoteStartIds.allocateNext(stationId)).isEqualTo(1);
        remoteStartIds.ensureAtLeast(stationId, 9);
        assertThat(remoteStartIds.allocateNext(stationId)).isEqualTo(10);
        assertThat(jdbc.queryForObject(
                "SELECT has_table_privilege(current_user, 'station_remote_start_id_counters', 'DELETE')",
                Boolean.class)).isFalse();
    }

    private static void bootstrapSplitIdentities() {
        JdbcTemplate admin = new JdbcTemplate(new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
        admin.execute("CREATE ROLE " + MIGRATOR + " LOGIN PASSWORD '" + MIGRATOR_PASSWORD + "' CREATEROLE");
        admin.execute("ALTER SCHEMA public OWNER TO " + MIGRATOR);
        admin.execute("GRANT CONNECT ON DATABASE " + POSTGRES.getDatabaseName() + " TO " + MIGRATOR);

        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), MIGRATOR, MIGRATOR_PASSWORD)
                .load()
                .migrate();

        admin.execute("""
                CREATE USER %s LOGIN PASSWORD '%s' IN ROLE voltgrid_station_runtime
                """.formatted(RUNTIME_LOGIN, RUNTIME_PASSWORD));
        admin.execute("GRANT CONNECT ON DATABASE " + POSTGRES.getDatabaseName() + " TO " + RUNTIME_LOGIN);
    }
}
