package com.voltgrid.station.persistence;

import com.voltgrid.station.support.TestPostgresCluster;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
class PromotionMigrationTests {
    private static String jdbcUrl;

    @BeforeAll
    static void migrate() {
        jdbcUrl = TestPostgresCluster.createMigratedDatabase();
    }

    @Test
    void createsTableAndRejectsLiveApplication() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                jdbcUrl, TestPostgresCluster.USERNAME, TestPostgresCluster.PASSWORD
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO promotion_rules (
                        id, organization_id, kind, disclosure_text, percent_off,
                        effective_from, status, live_application_authorized, note
                    ) VALUES (
                        'promo_1', 'org_voltgrid_default', 'PERCENT_DISCOUNT', 'disclosed', 10,
                        NOW(), 'PUBLISHED_SANDBOX', FALSE, 'sandbox'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO promotion_rules (
                            id, organization_id, kind, disclosure_text, percent_off,
                            effective_from, status, live_application_authorized, note
                        ) VALUES (
                            'promo_bad', 'org_voltgrid_default', 'OFF_PEAK', 'disclosed', NULL,
                            NOW(), 'PUBLISHED_SANDBOX', TRUE, 'must fail'
                        )
                        """);
            } catch (Exception error) {
                rejected = true;
            }
            assertThat(rejected).isTrue();

            try (ResultSet version = connection.createStatement().executeQuery(
                    "SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1"
            )) {
                assertThat(version.next()).isTrue();
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(52);
            }
        }
    }
}
