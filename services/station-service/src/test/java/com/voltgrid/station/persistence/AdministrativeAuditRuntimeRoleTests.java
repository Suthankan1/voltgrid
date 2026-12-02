package com.voltgrid.station.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
@Tag("integration")
class AdministrativeAuditRuntimeRoleTests {

    private static final String MIGRATION_ROLE = "station_migrator_audit_role";
    private static final String MIGRATION_PASSWORD = UUID.randomUUID().toString();
    private static final String RUNTIME_LOGIN = "audit_runtime_tester";
    private static final String RUNTIME_PASSWORD = UUID.randomUUID().toString();

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:18.6");

    @BeforeAll
    static void bootstrapRoles() {
        JdbcTemplate admin = administrator();
        admin.execute("CREATE ROLE " + MIGRATION_ROLE + " LOGIN PASSWORD '" + MIGRATION_PASSWORD + "' CREATEROLE");
        admin.execute("ALTER SCHEMA public OWNER TO " + MIGRATION_ROLE);
    }

    @BeforeEach
    void migrateFresh() {
        administrator().execute("DROP ROLE IF EXISTS " + RUNTIME_LOGIN);
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), MIGRATION_ROLE, MIGRATION_PASSWORD)
                .cleanDisabled(false)
                .load()
                .clean();
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), MIGRATION_ROLE, MIGRATION_PASSWORD)
                .load()
                .migrate();

        JdbcTemplate admin = administrator();
        admin.execute("""
                CREATE USER %s LOGIN PASSWORD '%s' IN ROLE voltgrid_station_runtime
                """.formatted(RUNTIME_LOGIN, RUNTIME_PASSWORD));
    }

    @Test
    void runtimeRoleMayInsertAndSelectButNotRewriteAuditEvents() {
        JdbcTemplate runtime = runtime();

        runtime.update("""
                INSERT INTO administrative_audit_events
                  (id, event_type, actor_id, resource_type, resource_id, action, outcome)
                VALUES ('evt-runtime-1', 'MEMBERSHIP_DENIED', 'actor-1', 'MEMBERSHIP', 'user-1', 'REVOKE', 'FAILURE')
                """);

        assertThat(runtime.queryForObject(
                "SELECT outcome FROM administrative_audit_events WHERE id = 'evt-runtime-1'",
                String.class)).isEqualTo("FAILURE");

        assertThat(runtime.queryForObject(
                """
                SELECT has_table_privilege('voltgrid_station_runtime', 'administrative_audit_events', 'INSERT')
                """,
                Boolean.class)).isTrue();
        assertThat(runtime.queryForObject(
                """
                SELECT has_table_privilege('voltgrid_station_runtime', 'administrative_audit_events', 'SELECT')
                """,
                Boolean.class)).isTrue();
        assertThat(runtime.queryForObject(
                """
                SELECT has_table_privilege('voltgrid_station_runtime', 'administrative_audit_events', 'UPDATE')
                """,
                Boolean.class)).isFalse();
        assertThat(runtime.queryForObject(
                """
                SELECT has_table_privilege('voltgrid_station_runtime', 'administrative_audit_events', 'DELETE')
                """,
                Boolean.class)).isFalse();
        assertThat(runtime.queryForObject(
                """
                SELECT has_table_privilege('voltgrid_station_runtime', 'administrative_audit_events', 'TRUNCATE')
                """,
                Boolean.class)).isFalse();

        for (String statement : List.of(
                "UPDATE administrative_audit_events SET outcome = 'REWRITTEN' WHERE id = 'evt-runtime-1'",
                "DELETE FROM administrative_audit_events WHERE id = 'evt-runtime-1'",
                "TRUNCATE administrative_audit_events")) {
            assertThatThrownBy(() -> runtime.execute(statement))
                    .rootCause()
                    .hasMessageContaining("permission denied");
        }

        assertThat(runtime.queryForObject(
                "SELECT outcome FROM administrative_audit_events WHERE id = 'evt-runtime-1'",
                String.class)).isEqualTo("FAILURE");
    }

    @Test
    void migrationOwnerStillBlockedByAppendOnlyTrigger() {
        JdbcTemplate owner = new JdbcTemplate(new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), MIGRATION_ROLE, MIGRATION_PASSWORD));
        owner.update("""
                INSERT INTO administrative_audit_events
                  (id, event_type, actor_id, resource_type, resource_id, action)
                VALUES ('evt-owner-1', 'STATION_REGISTERED', 'actor-2', 'STATION', 'station-1', 'REGISTER')
                """);

        assertThatThrownBy(() -> owner.execute(
                "UPDATE administrative_audit_events SET outcome = 'REWRITTEN' WHERE id = 'evt-owner-1'"))
                .hasMessageContaining("Administrative audit events are append-only");
    }

    private static JdbcTemplate administrator() {
        return new JdbcTemplate(new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
    }

    private static JdbcTemplate runtime() {
        return new JdbcTemplate(new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), RUNTIME_LOGIN, RUNTIME_PASSWORD));
    }
}
