package com.voltgrid.station.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class SolarBessMigrationTests {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6")
            .withDatabaseName("voltgrid_station")
            .withUsername("voltgrid")
            .withPassword("voltgrid_dev");

    @BeforeAll
    static void migrate() {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();
    }

    @Test
    void createsTablesAndRejectsLiveDispatchAuthorization() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO sites (id, organization_id, name, status, created_at)
                    VALUES ('site_sbs_1', 'org_voltgrid_default', 'Solar Site', 'ACTIVE', NOW())
                    ON CONFLICT (id) DO NOTHING
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO site_solar_bess_snapshots (
                        id, organization_id, site_id, observed_at,
                        meter_import_watts, pv_generation_watts, battery_power_watts, battery_soc_percent,
                        inverter_max_charge_watts, inverter_max_discharge_watts, grid_import_cap_watts,
                        meter_freshness, pv_freshness, battery_freshness, safe_fallback_active, note
                    ) VALUES (
                        'sbs_1', 'org_voltgrid_default', 'site_sbs_1', NOW(),
                        1000, 2000, 0, 50,
                        3000, 3000, 5000,
                        'FRESH', 'FRESH', 'FRESH', FALSE, 'verified'
                    )
                    """);

            connection.createStatement().executeUpdate("""
                    INSERT INTO solar_bess_optimization_plans (
                        id, organization_id, site_id, snapshot_id, status,
                        target_battery_power_watts, expected_grid_import_watts,
                        respects_battery_bounds, respects_inverter_limits, respects_grid_import_cap,
                        live_dispatch_authorized, rationale
                    ) VALUES (
                        'sbp_1', 'org_voltgrid_default', 'site_sbs_1', 'sbs_1', 'OPTIMIZED_SHADOW',
                        -1000, 2000,
                        TRUE, TRUE, TRUE,
                        FALSE, 'shadow only'
                    )
                    """);

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        INSERT INTO solar_bess_optimization_plans (
                            id, organization_id, site_id, snapshot_id, status,
                            target_battery_power_watts, expected_grid_import_watts,
                            respects_battery_bounds, respects_inverter_limits, respects_grid_import_cap,
                            live_dispatch_authorized, rationale
                        ) VALUES (
                            'sbp_bad', 'org_voltgrid_default', 'site_sbs_1', 'sbs_1', 'OPTIMIZED_SHADOW',
                            -1000, 2000,
                            TRUE, TRUE, TRUE,
                            TRUE, 'must fail'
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
                assertThat(version.getInt(1)).isGreaterThanOrEqualTo(48);
            }
        }
    }
}
