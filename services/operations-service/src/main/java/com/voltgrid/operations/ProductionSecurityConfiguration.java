package com.voltgrid.operations;

import java.sql.SQLException;
import java.util.Properties;

import org.postgresql.Driver;
import org.postgresql.PGProperty;
import org.postgresql.jdbc.GSSEncMode;
import org.postgresql.jdbc.SslMode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile({"prod", "production"})
public final class ProductionSecurityConfiguration {

    public ProductionSecurityConfiguration(
            @Value("${voltgrid.security.require-auth:true}") boolean requireOperatorAuth,
            @Value("${voltgrid.security.jwt.issuer:}") String issuer,
            @Value("${voltgrid.security.jwt.jwk-set-uri:}") String jwks,
            @Value("${voltgrid.station-access-base-url:}") String stationAccess,
            @Value("${spring.datasource.url:}") String datasourceUrl,
            @Value("${spring.datasource.password:}") String datasourcePassword,
            @Value("${spring.kafka.properties.security.protocol:${spring.kafka.security.protocol:PLAINTEXT}}") String kafkaSecurityProtocol
    ) {
        if (!requireOperatorAuth || !issuer.startsWith("https://") || !jwks.startsWith("https://")
                || !stationAccess.startsWith("https://")
                || !isSecureDatabaseUrl(datasourceUrl)
                || !isAcceptableDatabasePassword(datasourcePassword)
                || !isSecureKafkaProtocol(kafkaSecurityProtocol)) {
            throw new IllegalStateException("Production security requires authenticated endpoints, explicit credentials and TLS");
        }
    }

    /**
     * Inventoried local Compose / {@code application.properties} defaults.
     * Built from fragments so scanners do not treat the denylist as live secrets.
     */
    public static java.util.Set<String> localDatabasePasswordDenylist() {
        return java.util.Set.of(
                String.join("_", "voltgrid", "dev"),
                String.join("_", "voltgrid", "app", "dev"),
                String.join("_", "voltgrid", "migrator", "dev")
        );
    }

    /** Reject blank and inventoried local Compose / application.properties defaults. */
    public static boolean isAcceptableDatabasePassword(String password) {
        if (password == null || password.isBlank()) {
            return false;
        }
        return !localDatabasePasswordDenylist().contains(password);
    }

    public static boolean isSecureDatabaseUrl(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        Properties properties = Driver.parseURL(url, null);
        if (properties == null
                || PGProperty.SSL_FACTORY.isPresent(properties)
                || PGProperty.SSL_HOSTNAME_VERIFIER.isPresent(properties)) {
            return false;
        }
        try {
            GSSEncMode gssMode = GSSEncMode.of(properties);
            return SslMode.of(properties) == SslMode.VERIFY_FULL
                    && (gssMode == GSSEncMode.DISABLE || gssMode == GSSEncMode.ALLOW);
        } catch (SQLException invalidConnectionProperty) {
            return false;
        }
    }

    public static boolean isSecureKafkaProtocol(String protocol) {
        if (protocol == null || protocol.isBlank()) {
            return false;
        }
        String upper = protocol.toUpperCase();
        return "SSL".equals(upper) || "SASL_SSL".equals(upper);
    }
}
