package com.voltgrid.station;

import com.voltgrid.station.application.CommandDispatchSealer;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductionSecurityConfigurationTests {

    private static final String VALID_ISSUER = "https://idp.voltgrid.internal/realms/voltgrid";
    private static final String VALID_JWKS = "https://idp.voltgrid.internal/realms/voltgrid/protocol/openid-connect/certs";
    private static final String VALID_STATION_KEY = "station-service-production-secret-key-at-least-32-chars";
    private static final String VALID_DB_URL = "jdbc:postgresql://db.voltgrid.internal:5432/voltgrid_station?sslmode=verify-full&sslrootcert=/etc/ssl/certs/rds.pem";
    private static final String VALID_DB_PASSWORD = String.join("-", "prod", "fixture", "station", "db", "credential");
    private static final String VALID_KAFKA_PROTOCOL = "SSL";
    private static final String VALID_DISPATCH_KEY = "production-command-dispatch-key-material";

    @Test
    void allowsValidProductionConfiguration() {
        assertThatCode(() -> underTest(
                true,
                true,
                true,
                true,
                VALID_ISSUER,
                VALID_JWKS,
                VALID_STATION_KEY,
                VALID_DB_URL,
                VALID_KAFKA_PROTOCOL
        )).doesNotThrowAnyException();
    }

    @Test
    void rejectsPlaintextDatabaseUrl() {
        assertThatThrownBy(() -> underTest(
                true,
                true,
                true,
                true,
                VALID_ISSUER,
                VALID_JWKS,
                VALID_STATION_KEY,
                "jdbc:postgresql://db.voltgrid.internal:5432/voltgrid_station",
                VALID_KAFKA_PROTOCOL
        )).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Production security requires authenticated endpoints, explicit credentials and TLS");
    }

    @Test
    void rejectsInventoriedLocalDatabasePasswords() {
        assertThat(ProductionSecurityConfiguration.isAcceptableDatabasePassword(VALID_DB_PASSWORD)).isTrue();
        assertThat(ProductionSecurityConfiguration.isAcceptableDatabasePassword("")).isFalse();
        assertThat(ProductionSecurityConfiguration.isAcceptableDatabasePassword(null)).isFalse();
        assertThat(ProductionSecurityConfiguration.localDatabasePasswordDenylist()).hasSize(3);

        for (String localPassword : ProductionSecurityConfiguration.localDatabasePasswordDenylist()) {
            assertThat(ProductionSecurityConfiguration.isAcceptableDatabasePassword(localPassword))
                    .as("denylist entry").isFalse();
            assertThatThrownBy(() -> new ProductionSecurityConfiguration(
                    true,
                    true,
                    true,
                    true,
                    VALID_ISSUER,
                    VALID_JWKS,
                    VALID_STATION_KEY,
                    VALID_DB_URL,
                    localPassword,
                    VALID_DB_PASSWORD,
                    VALID_KAFKA_PROTOCOL,
                    VALID_DISPATCH_KEY
            )).as("datasource denylist").isInstanceOf(IllegalStateException.class);

            assertThatThrownBy(() -> new ProductionSecurityConfiguration(
                    true,
                    true,
                    true,
                    true,
                    VALID_ISSUER,
                    VALID_JWKS,
                    VALID_STATION_KEY,
                    VALID_DB_URL,
                    VALID_DB_PASSWORD,
                    localPassword,
                    VALID_KAFKA_PROTOCOL,
                    VALID_DISPATCH_KEY
            )).as("flyway denylist").isInstanceOf(IllegalStateException.class);
        }

        assertThatThrownBy(() -> new ProductionSecurityConfiguration(
                true,
                true,
                true,
                true,
                VALID_ISSUER,
                VALID_JWKS,
                VALID_STATION_KEY,
                VALID_DB_URL,
                "",
                VALID_DB_PASSWORD,
                VALID_KAFKA_PROTOCOL,
                VALID_DISPATCH_KEY
        )).as("blank datasource password").isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsPlaintextKafkaProtocol() {
        assertThatThrownBy(() -> underTest(
                true,
                true,
                true,
                true,
                VALID_ISSUER,
                VALID_JWKS,
                VALID_STATION_KEY,
                VALID_DB_URL,
                "PLAINTEXT"
        )).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsDisabledSecureTransport() {
        assertThatThrownBy(() -> underTest(
                true,
                true,
                false,
                true,
                VALID_ISSUER,
                VALID_JWKS,
                VALID_STATION_KEY,
                VALID_DB_URL,
                VALID_KAFKA_PROTOCOL
        )).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsDisabledGrpcTls() {
        assertThatThrownBy(() -> underTest(
                true,
                true,
                true,
                false,
                VALID_ISSUER,
                VALID_JWKS,
                VALID_STATION_KEY,
                VALID_DB_URL,
                VALID_KAFKA_PROTOCOL
        )).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsShortStationKey() {
        assertThatThrownBy(() -> underTest(
                true,
                true,
                true,
                true,
                VALID_ISSUER,
                VALID_JWKS,
                "short-key",
                VALID_DB_URL,
                VALID_KAFKA_PROTOCOL
        )).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsInsecureHttpIssuerOrJwks() {
        assertThatThrownBy(() -> underTest(
                true,
                true,
                true,
                true,
                "http://idp.voltgrid.internal",
                VALID_JWKS,
                VALID_STATION_KEY,
                VALID_DB_URL,
                VALID_KAFKA_PROTOCOL
        )).isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> underTest(
                true,
                true,
                true,
                true,
                VALID_ISSUER,
                "http://idp.voltgrid.internal/jwks",
                VALID_STATION_KEY,
                VALID_DB_URL,
                VALID_KAFKA_PROTOCOL
        )).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void validatesDatabaseSslModes() {
        assertThat(ProductionSecurityConfiguration.isSecureDatabaseUrl("jdbc:postgresql://host:5432/db?sslmode=verify-full")).isTrue();
        assertThat(ProductionSecurityConfiguration.isSecureDatabaseUrl("jdbc:postgresql://host:5432/db?sslmode=verify-ca")).isFalse();
        assertThat(ProductionSecurityConfiguration.isSecureDatabaseUrl("jdbc:postgresql://host:5432/db?ssl=true")).isTrue();
        assertThat(ProductionSecurityConfiguration.isSecureDatabaseUrl("jdbc:postgresql://host:5432/db?sslmode=require")).isFalse();
        assertThat(ProductionSecurityConfiguration.isSecureDatabaseUrl("jdbc:postgresql://host:5432/db")).isFalse();
        assertThat(ProductionSecurityConfiguration.isSecureDatabaseUrl("")).isFalse();
        assertThat(ProductionSecurityConfiguration.isSecureDatabaseUrl(null)).isFalse();
        assertThat(ProductionSecurityConfiguration.isSecureDatabaseUrl(
                "jdbc:postgresql://host/db?sslmode=verify%2Dfull")).isTrue();

        for (String properties : new String[] {
                "applicationName=sslmode%3Dverify-full",
                "sslmode=verify-full-extra",
                "sslmode=verify-full&sslmode=disable",
                "ssl=true&sslmode=disable",
                "sslmode=verify-full&sslfactory=org.postgresql.ssl.NonValidatingFactory",
                "sslmode=verify-full&sslhostnameverifier=com.example.CustomVerifier",
                "sslmode=verify-full&gssEncMode=require",
                "sslmode=verify%ZZ"
        }) {
            assertThat(ProductionSecurityConfiguration.isSecureDatabaseUrl(
                    "jdbc:postgresql://host/db?" + properties)).as(properties).isFalse();
        }
    }

    @Test
    void rejectsLocalCommandDispatchKey() {
        assertThat(ProductionSecurityConfiguration.isAcceptableCommandDispatchKey(VALID_DISPATCH_KEY)).isTrue();
        assertThat(ProductionSecurityConfiguration.isAcceptableCommandDispatchKey(
                CommandDispatchSealer.LOCAL_DISPATCH_FIXTURE)).isFalse();
        assertThat(ProductionSecurityConfiguration.isAcceptableCommandDispatchKey("short")).isFalse();
        assertThatThrownBy(() -> new ProductionSecurityConfiguration(
                true,
                true,
                true,
                true,
                VALID_ISSUER,
                VALID_JWKS,
                VALID_STATION_KEY,
                VALID_DB_URL,
                VALID_DB_PASSWORD,
                VALID_DB_PASSWORD,
                VALID_KAFKA_PROTOCOL,
                CommandDispatchSealer.LOCAL_DISPATCH_FIXTURE
        )).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void validatesKafkaProtocols() {
        assertThat(ProductionSecurityConfiguration.isSecureKafkaProtocol("SSL")).isTrue();
        assertThat(ProductionSecurityConfiguration.isSecureKafkaProtocol("SASL_SSL")).isTrue();
        assertThat(ProductionSecurityConfiguration.isSecureKafkaProtocol("PLAINTEXT")).isFalse();
        assertThat(ProductionSecurityConfiguration.isSecureKafkaProtocol("SASL_PLAINTEXT")).isFalse();
        assertThat(ProductionSecurityConfiguration.isSecureKafkaProtocol(null)).isFalse();
    }

    private static ProductionSecurityConfiguration underTest(
            boolean requireOperatorAuth,
            boolean requireDeviceAuth,
            boolean requireSecureTransport,
            boolean grpcTls,
            String issuer,
            String jwks,
            String stationKey,
            String datasourceUrl,
            String kafkaSecurityProtocol
    ) {
        return new ProductionSecurityConfiguration(
                requireOperatorAuth,
                requireDeviceAuth,
                requireSecureTransport,
                grpcTls,
                issuer,
                jwks,
                stationKey,
                datasourceUrl,
                VALID_DB_PASSWORD,
                VALID_DB_PASSWORD,
                kafkaSecurityProtocol,
                VALID_DISPATCH_KEY
        );
    }
}
