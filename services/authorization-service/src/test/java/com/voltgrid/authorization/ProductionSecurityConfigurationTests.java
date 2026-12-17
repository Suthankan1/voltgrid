package com.voltgrid.authorization;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductionSecurityConfigurationTests {

    private static final String VALID_BUNDLE = "authorization-server-bundle";
    private static final String VALID_DB_URL = "jdbc:postgresql://db.voltgrid.internal:5432/voltgrid_authorization?sslmode=verify-full&sslrootcert=/etc/ssl/certs/rds.pem";
    private static final String VALID_DB_PASSWORD = String.join("-", "prod", "fixture", "authorization", "db", "credential");

    @Test
    void allowsValidProductionConfiguration() {
        assertThatCode(() -> new ProductionSecurityConfiguration(
                true,
                true,
                true,
                VALID_BUNDLE,
                VALID_DB_URL,
                VALID_DB_PASSWORD
        )).doesNotThrowAnyException();
    }

    @Test
    void rejectsPlaintextDatabaseUrl() {
        assertThatThrownBy(() -> new ProductionSecurityConfiguration(
                true,
                true,
                true,
                VALID_BUNDLE,
                "jdbc:postgresql://db.voltgrid.internal:5432/voltgrid_authorization",
                VALID_DB_PASSWORD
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
                    VALID_BUNDLE,
                    VALID_DB_URL,
                    localPassword
            )).as("denylist").isInstanceOf(IllegalStateException.class);
        }

        assertThatThrownBy(() -> new ProductionSecurityConfiguration(
                true,
                true,
                true,
                VALID_BUNDLE,
                VALID_DB_URL,
                ""
        )).as("blank password").isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsDisabledGrpcTls() {
        assertThatThrownBy(() -> new ProductionSecurityConfiguration(
                true,
                true,
                false,
                VALID_BUNDLE,
                VALID_DB_URL,
                VALID_DB_PASSWORD
        )).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsBlankSslBundle() {
        assertThatThrownBy(() -> new ProductionSecurityConfiguration(
                true,
                true,
                true,
                "",
                VALID_DB_URL,
                VALID_DB_PASSWORD
        )).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsDisabledServiceAuthOrInsecureKeys() {
        assertThatThrownBy(() -> new ProductionSecurityConfiguration(
                false,
                true,
                true,
                VALID_BUNDLE,
                VALID_DB_URL,
                VALID_DB_PASSWORD
        )).isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> new ProductionSecurityConfiguration(
                true,
                false,
                true,
                VALID_BUNDLE,
                VALID_DB_URL,
                VALID_DB_PASSWORD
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
}
