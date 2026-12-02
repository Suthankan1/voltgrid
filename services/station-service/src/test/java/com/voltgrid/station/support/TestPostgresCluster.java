package com.voltgrid.station.support;

import org.flywaydb.core.Flyway;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Shared per-JVM PostgreSQL container providing isolated databases per caller.
 * Preserves full schema and data isolation across cached Spring contexts and
 * migration tests while avoiding repeated container startups.
 */
public final class TestPostgresCluster {

    public static final String USERNAME = "voltgrid";
    public static final String PASSWORD = "voltgrid_test";
    private static final String TEMPLATE_DB = "vg_station_template";
    private static final AtomicInteger DB_SEQUENCE = new AtomicInteger();

    private static final PostgreSQLContainer CONTAINER = new PostgreSQLContainer("postgres:18.6")
            .withDatabaseName("postgres")
            .withUsername(USERNAME)
            .withPassword(PASSWORD)
            .withCommand(
                    "postgres",
                    "-c", "max_connections=500",
                    "-c", "fsync=off",
                    "-c", "synchronous_commit=off",
                    "-c", "full_page_writes=off"
            );

    private static volatile boolean templateInitialized = false;

    private TestPostgresCluster() {
    }

    private static void ensureStarted() {
        if (!CONTAINER.isRunning()) {
            synchronized (TestPostgresCluster.class) {
                if (!CONTAINER.isRunning()) {
                    CONTAINER.start();
                }
            }
        }
        if (!templateInitialized) {
            synchronized (TestPostgresCluster.class) {
                if (!templateInitialized) {
                    createDatabase(TEMPLATE_DB, null);
                    Flyway.configure()
                            .dataSource(jdbcUrlFor(TEMPLATE_DB), USERNAME, PASSWORD)
                            .locations("classpath:db/migration")
                            .load()
                            .migrate();
                    terminateConnections(TEMPLATE_DB);
                    templateInitialized = true;
                }
            }
        }
    }

    public static String createMigratedDatabase() {
        ensureStarted();
        String dbName = "vg_ctx_" + DB_SEQUENCE.incrementAndGet();
        synchronized (TestPostgresCluster.class) {
            createDatabase(dbName, TEMPLATE_DB);
        }
        return jdbcUrlFor(dbName);
    }

    public static String jdbcUrlFor(String dbName) {
        return "jdbc:postgresql://" + CONTAINER.getHost() + ":" + CONTAINER.getMappedPort(5432) + "/" + dbName;
    }

    private static void createDatabase(String dbName, String template) {
        String adminUrl = jdbcUrlFor("postgres");
        try (Connection conn = DriverManager.getConnection(adminUrl, USERNAME, PASSWORD);
             Statement stmt = conn.createStatement()) {
            String sql = template == null
                    ? "CREATE DATABASE " + dbName + " OWNER " + USERNAME
                    : "CREATE DATABASE " + dbName + " TEMPLATE " + template + " OWNER " + USERNAME;
            stmt.execute(sql);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create isolated test database " + dbName, e);
        }
    }

    private static void terminateConnections(String dbName) {
        String adminUrl = jdbcUrlFor("postgres");
        try (Connection conn = DriverManager.getConnection(adminUrl, USERNAME, PASSWORD);
             Statement stmt = conn.createStatement()) {
            stmt.execute("SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname = '"
                    + dbName + "' AND pid <> pg_backend_pid()");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to terminate template connections for " + dbName, e);
        }
    }
}
