package com.voltgrid.authorization;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Per-context isolated database backed by the shared JVM Postgres container.
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {

    @Bean
    DynamicPropertyRegistrar testKeys() {
        var random = new SecureRandom();
        var fingerprintKey = HexFormat.of().formatHex(random.generateSeed(32));
        var stationServiceKey = HexFormat.of().formatHex(random.generateSeed(32));
        String jdbcUrl = TestPostgresCluster.createMigratedDatabase();
        return registry -> {
            registry.add("voltgrid.authorization.token-hmac-key", () -> fingerprintKey);
            registry.add("voltgrid.service-auth.service-keys.station-service", () -> stationServiceKey);
            registry.add("spring.datasource.url", () -> jdbcUrl);
            registry.add("spring.datasource.username", () -> TestPostgresCluster.USERNAME);
            registry.add("spring.datasource.password", () -> TestPostgresCluster.PASSWORD);
            registry.add("spring.flyway.user", () -> TestPostgresCluster.USERNAME);
            registry.add("spring.flyway.password", () -> TestPostgresCluster.PASSWORD);
            registry.add("spring.datasource.hikari.maximum-pool-size", () -> "4");
        };
    }
}
