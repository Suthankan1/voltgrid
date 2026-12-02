package com.voltgrid.station.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VG-205 residual: Station tenant-scoped list EXPLAIN plans must use V58 covering indexes.
 * Mirrors the Operations query-plan cell in docs/audit/verification/vg-205/02-… for Station lists.
 */
@Testcontainers
class Vg205StationListExplainPlanIntegrationTests {

    private static final String TARGET_ORG = "org_explain_target";
    private static final String FILLER_ORG = "org_explain_filler";
    private static final String TARGET_SITE = "site_explain_target";
    private static final String FILLER_SITE = "site_explain_filler";

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6")
            .withDatabaseName("voltgrid_station")
            .withUsername("voltgrid")
            .withPassword("voltgrid_dev");

    @BeforeAll
    static void migrateSeedAndAnalyze() throws Exception {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();

        try (Connection connection = open()) {
            seedOrganizationsAndSites(connection);
            seedStations(connection, TARGET_ORG, TARGET_SITE, "st_t_", 800);
            seedStations(connection, FILLER_ORG, FILLER_SITE, "st_f_", 3200);
            seedSites(connection, TARGET_ORG, "site_t_", 400);
            seedSites(connection, FILLER_ORG, "site_f_", 1600);
            seedMemberships(connection, TARGET_ORG, "mem_t_", "user_t_", 400);
            seedMemberships(connection, FILLER_ORG, "mem_f_", "user_f_", 1600);
            seedTransactions(connection, "st_t_", 800, 3);
            try (Statement analyze = connection.createStatement()) {
                analyze.execute("ANALYZE charging_stations");
                analyze.execute("ANALYZE sites");
                analyze.execute("ANALYZE organization_memberships");
                analyze.execute("ANALYZE charging_transactions");
            }
        }
    }

    @Test
    void chargingStationsOrgScopedListUsesV58CoveringIndex() throws Exception {
        String plan = explain("""
                SELECT id, name, status, organization_id, site_id
                FROM charging_stations
                WHERE organization_id = '%s'
                ORDER BY id ASC
                LIMIT 101
                """.formatted(TARGET_ORG));

        assertUsesIndex(plan, "idx_charging_stations_org_id");
        assertThat(plan.toLowerCase(Locale.ROOT)).contains("rows=");
    }

    @Test
    void sitesOrgScopedListUsesV58CoveringIndex() throws Exception {
        String plan = explain("""
                SELECT id, organization_id, name, status
                FROM sites
                WHERE organization_id = '%s'
                ORDER BY id ASC
                LIMIT 101
                """.formatted(TARGET_ORG));

        assertUsesIndex(plan, "idx_sites_organization_id");
    }

    @Test
    void membershipsOrgScopedListUsesV58CoveringIndex() throws Exception {
        String plan = explain("""
                SELECT id, organization_id, user_id, role, status
                FROM organization_memberships
                WHERE organization_id = '%s'
                ORDER BY id ASC
                LIMIT 101
                """.formatted(TARGET_ORG));

        assertUsesIndex(plan, "idx_org_memberships_org_id");
    }

    @Test
    void chargingTransactionsStartedOrderUsesV58CoveringIndex() throws Exception {
        String plan = explain("""
                SELECT station_id, transaction_id, status, started_at
                FROM charging_transactions
                ORDER BY started_at DESC, station_id ASC, transaction_id ASC
                LIMIT 101
                """);

        assertUsesIndex(plan, "idx_charging_transactions_started");
    }

    private static void assertUsesIndex(String plan, String indexName) {
        assertThat(plan)
                .as("EXPLAIN plan must reference covering index %s%n%s", indexName, plan)
                .contains(indexName);
        assertThat(plan.toLowerCase(Locale.ROOT))
                .as("plan should be an index access path%n%s", plan)
                .containsAnyOf("index scan", "index only scan", "bitmap index scan");
    }

    private static String explain(String sql) throws Exception {
        try (Connection connection = open();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT) " + sql)) {
            StringBuilder plan = new StringBuilder();
            while (rs.next()) {
                plan.append(rs.getString(1)).append('\n');
            }
            return plan.toString();
        }
    }

    private static Connection open() throws Exception {
        return DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        );
    }

    private static void seedOrganizationsAndSites(Connection connection) throws Exception {
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    INSERT INTO organizations (id, name, status)
                    VALUES
                      ('%s', 'Explain Target Org', 'ACTIVE'),
                      ('%s', 'Explain Filler Org', 'ACTIVE')
                    ON CONFLICT (id) DO NOTHING
                    """.formatted(TARGET_ORG, FILLER_ORG));
            statement.execute("""
                    INSERT INTO sites (id, organization_id, name, status)
                    VALUES
                      ('%s', '%s', 'Target Seed Site', 'ACTIVE'),
                      ('%s', '%s', 'Filler Seed Site', 'ACTIVE')
                    ON CONFLICT (id) DO NOTHING
                    """.formatted(TARGET_SITE, TARGET_ORG, FILLER_SITE, FILLER_ORG));
        }
    }

    private static void seedStations(
            Connection connection,
            String organizationId,
            String siteId,
            String idPrefix,
            int count
    ) throws Exception {
        try (PreparedStatement ps = connection.prepareStatement("""
                INSERT INTO charging_stations (id, name, status, organization_id, site_id)
                VALUES (?, ?, 'AVAILABLE', ?, ?)
                ON CONFLICT (id) DO NOTHING
                """)) {
            for (int i = 0; i < count; i++) {
                ps.setString(1, idPrefix + i);
                ps.setString(2, "Station " + i);
                ps.setString(3, organizationId);
                ps.setString(4, siteId);
                ps.addBatch();
                if (i % 500 == 499) {
                    ps.executeBatch();
                }
            }
            ps.executeBatch();
        }
    }

    private static void seedSites(
            Connection connection,
            String organizationId,
            String idPrefix,
            int count
    ) throws Exception {
        try (PreparedStatement ps = connection.prepareStatement("""
                INSERT INTO sites (id, organization_id, name, status)
                VALUES (?, ?, ?, 'ACTIVE')
                ON CONFLICT (id) DO NOTHING
                """)) {
            for (int i = 0; i < count; i++) {
                ps.setString(1, idPrefix + i);
                ps.setString(2, organizationId);
                ps.setString(3, "Site " + i);
                ps.addBatch();
                if (i % 500 == 499) {
                    ps.executeBatch();
                }
            }
            ps.executeBatch();
        }
    }

    private static void seedMemberships(
            Connection connection,
            String organizationId,
            String idPrefix,
            String userPrefix,
            int count
    ) throws Exception {
        try (PreparedStatement ps = connection.prepareStatement("""
                INSERT INTO organization_memberships (
                    id, organization_id, user_id, user_email, role, status
                ) VALUES (?, ?, ?, ?, 'OPERATOR', 'ACTIVE')
                ON CONFLICT (organization_id, user_id) DO NOTHING
                """)) {
            for (int i = 0; i < count; i++) {
                ps.setString(1, idPrefix + i);
                ps.setString(2, organizationId);
                ps.setString(3, userPrefix + i);
                ps.setString(4, userPrefix + i + "@example.test");
                ps.addBatch();
                if (i % 500 == 499) {
                    ps.executeBatch();
                }
            }
            ps.executeBatch();
        }
    }

    private static void seedTransactions(
            Connection connection,
            String stationPrefix,
            int stationCount,
            int perStation
    ) throws Exception {
        Instant base = Instant.parse("2026-01-01T00:00:00Z");
        try (PreparedStatement ps = connection.prepareStatement("""
                INSERT INTO charging_transactions (
                    station_id, transaction_id, evse_id, connector_id,
                    status, started_at, last_sequence_number
                ) VALUES (?, ?, 1, 1, 'ENDED', ?, 1)
                ON CONFLICT (station_id, transaction_id) DO NOTHING
                """)) {
            int n = 0;
            for (int s = 0; s < stationCount; s++) {
                for (int t = 0; t < perStation; t++) {
                    ps.setString(1, stationPrefix + s);
                    ps.setString(2, "tx-" + s + "-" + t);
                    ps.setTimestamp(3, Timestamp.from(base.plus(n, ChronoUnit.MINUTES)));
                    ps.addBatch();
                    n++;
                    if (n % 500 == 0) {
                        ps.executeBatch();
                    }
                }
            }
            ps.executeBatch();
        }
    }
}
