package com.voltgrid.station.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
<<<<<<< Updated upstream
 * Shared Postgres for station ITs. Reuse is enabled via {@code testcontainers.properties}
 * so successive Spring contexts avoid container churn on CI.
=======
 * Per-context Postgres for station ITs.
 * Container reuse is intentionally off: shared DB polluted GraphQL pagination assertions
 * and exhausted Postgres max_connections across cached Spring contexts.
>>>>>>> Stashed changes
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6")
            .withDatabaseName("voltgrid_station")
            .withUsername("voltgrid")
            .withPassword("voltgrid_test")
            .withReuse(true);

    static {
        POSTGRES.start();
    }

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return POSTGRES;
    }
}
