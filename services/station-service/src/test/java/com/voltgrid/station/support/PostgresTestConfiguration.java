package com.voltgrid.station.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Per-context Postgres for station ITs.
 * Container reuse is intentionally off: shared DB polluted GraphQL pagination assertions
 * and exhausted Postgres max_connections across cached Spring contexts.
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer("postgres:18.6")
                .withDatabaseName("voltgrid_station")
                .withUsername("voltgrid")
                .withPassword("voltgrid_test");
    }
}
