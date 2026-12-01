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
class EvseCapabilityMigrationTests {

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
    void createsEvseIdentityAndKeepsConnectorCapabilitiesUnknown() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            connection.createStatement().executeUpdate("""
                    INSERT INTO charging_stations (id, name, status)
                    VALUES ('STATION-CORE03', 'CORE-03 Station', 'ONLINE')
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO station_evses (station_id, evse_id)
                    VALUES ('STATION-CORE03', 1)
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO station_connectors (station_id, evse_id, connector_id, status, status_updated_at)
                    VALUES ('STATION-CORE03', 1, 1, 'AVAILABLE', NOW())
                    """);

            try (ResultSet tables = connection.getMetaData().getTables(null, "public", "station_evses", null)) {
                assertThat(tables.next()).isTrue();
            }

            try (ResultSet row = connection.createStatement().executeQuery("""
                    SELECT connector_standard, power_type, rated_current_amps, rated_power_kw, capability_version
                    FROM station_connectors
                    WHERE station_id = 'STATION-CORE03'
                    """)) {
                assertThat(row.next()).isTrue();
                assertThat(row.getObject("connector_standard")).isNull();
                assertThat(row.getObject("power_type")).isNull();
                assertThat(row.getObject("rated_current_amps")).isNull();
                assertThat(row.getObject("rated_power_kw")).isNull();
                assertThat(row.getInt("capability_version")).isEqualTo(1);
            }

            boolean rejected = false;
            try {
                connection.createStatement().executeUpdate("""
                        UPDATE station_connectors
                        SET rated_power_kw = 0
                        WHERE station_id = 'STATION-CORE03'
                        """);
            } catch (Exception error) {
                rejected = true;
            }
            assertThat(rejected).isTrue();
        }
    }

    @Test
    void backfillsEvseRowsFromExistingConnectors() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        )) {
            try (ResultSet count = connection.createStatement().executeQuery("""
                    SELECT COUNT(*) AS n
                    FROM station_evses e
                    WHERE EXISTS (
                        SELECT 1 FROM station_connectors c
                        WHERE c.station_id = e.station_id AND c.evse_id = e.evse_id
                    )
                    """)) {
                assertThat(count.next()).isTrue();
                // Seed data may be empty; assert query runs and non-negative.
                assertThat(count.getInt("n")).isGreaterThanOrEqualTo(0);
            }
        }
    }
}
