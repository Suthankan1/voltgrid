package com.voltgrid.station.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

/**
 * Per-context isolated database backed by the shared JVM Postgres container.
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {

    @Bean
    DynamicPropertyRegistrar postgresProperties() {
        String jdbcUrl = TestPostgresCluster.createMigratedDatabase();
        return registry -> {
            registry.add("spring.datasource.url", () -> jdbcUrl);
            registry.add("spring.datasource.username", () -> TestPostgresCluster.USERNAME);
            registry.add("spring.datasource.password", () -> TestPostgresCluster.PASSWORD);
            registry.add("spring.flyway.user", () -> TestPostgresCluster.USERNAME);
            registry.add("spring.flyway.password", () -> TestPostgresCluster.PASSWORD);
            registry.add("spring.datasource.hikari.maximum-pool-size", () -> "4");
        };
    }
}
