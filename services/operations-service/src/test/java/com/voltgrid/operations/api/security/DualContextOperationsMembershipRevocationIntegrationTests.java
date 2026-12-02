package com.voltgrid.operations.api.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import com.voltgrid.operations.OperationsServiceApplication;
import com.voltgrid.operations.projection.station.StationStatusProjectionEntity;
import com.voltgrid.operations.projection.station.StationStatusProjectionRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Membership revocation across independent Operations Service Spring contexts.
 * Station membership is consulted on every request; flipping the shared Station
 * fixture to 403 denies the same unexpired bearer on Ops instance B without restart.
 */
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DualContextOperationsMembershipRevocationIntegrationTests {

    private static final String ISSUER = "https://issuer.example.test/realms/ops-dual-membership";
    private static final String AUDIENCE = "voltgrid-ops-dual-membership";
    private static final String SUBJECT = "ops-dual-operator";
    private static final String ORG = "ops-dual-org";
    private static final String STATION = "ops-dual-station";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6")
            .withDatabaseName("voltgrid_operations")
            .withUsername("voltgrid")
            .withPassword("voltgrid_dev");

    private HttpServer fixtureServer;
    private RSAKey trusted;
    private ConfigurableApplicationContext instanceA;
    private ConfigurableApplicationContext instanceB;
    private final AtomicBoolean membershipAllowed = new AtomicBoolean(true);
    private final AtomicInteger stationAccessRequests = new AtomicInteger();
    private final AtomicInteger deniedAuditRequests = new AtomicInteger();
    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @BeforeAll
    void startIndependentInstances() throws Exception {
        trusted = new RSAKeyGenerator(2048).keyID("trusted").generate();
        fixtureServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        byte[] jwks = new JWKSet(trusted.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
        fixtureServer.createContext("/jwks", exchange -> {
            try (exchange) {
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, jwks.length);
                exchange.getResponseBody().write(jwks);
            }
        });
        fixtureServer.createContext("/api/operator/organization-access", exchange -> {
            try (exchange) {
                stationAccessRequests.incrementAndGet();
                String header = exchange.getRequestHeaders().getFirst("Authorization");
                boolean member = false;
                if ("GET".equals(exchange.getRequestMethod())
                        && ("organizationId=" + ORG).equals(exchange.getRequestURI().getRawQuery())
                        && header != null
                        && header.startsWith("Bearer ")) {
                    try {
                        member = SUBJECT.equals(
                                SignedJWT.parse(header.substring(7)).getJWTClaimsSet().getSubject()
                        ) && membershipAllowed.get();
                    } catch (java.text.ParseException ignored) {
                        // Deny unparseable fixture identity.
                    }
                }
                if (member) {
                    byte[] body = JSON.writeValueAsBytes(Map.of("organizationId", ORG, "role", "OPERATOR"));
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                } else {
                    exchange.sendResponseHeaders(403, -1);
                }
            }
        });
        fixtureServer.createContext("/api/operator/denied-audit", exchange -> {
            try (exchange) {
                deniedAuditRequests.incrementAndGet();
                String header = exchange.getRequestHeaders().getFirst("Authorization");
                int status = "POST".equals(exchange.getRequestMethod())
                        && header != null
                        && header.startsWith("Bearer ")
                        ? 202
                        : 401;
                exchange.sendResponseHeaders(status, -1);
            }
        });
        fixtureServer.start();

        String jwksUri = "http://127.0.0.1:" + fixtureServer.getAddress().getPort() + "/jwks";
        String stationBase = "http://127.0.0.1:" + fixtureServer.getAddress().getPort();
        instanceA = startInstance("operations-membership-a", freePort(), jwksUri, stationBase);
        instanceB = startInstance("operations-membership-b", freePort(), jwksUri, stationBase);
        assertThat(instanceA).isNotSameAs(instanceB);

        Instant now = Instant.now();
        instanceA.getBean(StationStatusProjectionRepository.class).save(
                new StationStatusProjectionEntity(STATION, ORG, "ONLINE", UUID.randomUUID(), now, now)
        );
        instanceA.getBean(StationStatusProjectionRepository.class).save(
                new StationStatusProjectionEntity(
                        "ops-dual-foreign", "ops-dual-other-org", "OFFLINE", UUID.randomUUID(), now, now
                )
        );
    }

    @AfterAll
    void stopIndependentInstances() {
        if (instanceB != null) {
            instanceB.close();
        }
        if (instanceA != null) {
            instanceA.close();
        }
        if (fixtureServer != null) {
            fixtureServer.stop(0);
        }
        client.close();
    }

    @Test
    void revokeOnSharedStationFixtureDeniesSameTokenOnBothOpsInstances() throws Exception {
        String token = signed();
        membershipAllowed.set(true);

        assertAuthorized(instanceA, token);
        assertAuthorized(instanceB, token);

        // Simulate Station membership revoke/downgrade without restarting Ops.
        membershipAllowed.set(false);

        assertMembershipDenied(instanceB, token);
        assertMembershipDenied(instanceA, token);

        membershipAllowed.set(true);
        assertAuthorized(instanceB, token);
    }

    @Test
    void foreignOrganizationDenialStillForwardsDeniedAuditFromEitherInstance() throws Exception {
        String token = signed();
        membershipAllowed.set(true);
        int deniedBefore = deniedAuditRequests.get();

        HttpResponse<String> response = graphQl(instanceB, token, """
                {
                  stationStatus(stationId: "ops-dual-foreign", organizationId: "ops-dual-other-org") {
                    stationId
                  }
                }
                """);
        assertThat(response.statusCode()).isIn(200, 403);
        JsonNode body = JSON.readTree(response.body());
        assertThat(body.has("errors") || response.statusCode() == 403).isTrue();
        assertThat(body.at("/data/stationStatus").isNull() || body.at("/data").isNull()).isTrue();
        assertThat(deniedAuditRequests.get()).isEqualTo(deniedBefore + 1);
    }

    private void assertAuthorized(ConfigurableApplicationContext context, String token) throws Exception {
        HttpResponse<String> response = graphQl(context, token, """
                { stationStatus(stationId: "%s", organizationId: "%s") { stationId currentStatus } }
                """.formatted(STATION, ORG));
        assertThat(response.statusCode()).isEqualTo(200);
        JsonNode body = JSON.readTree(response.body());
        assertThat(body.has("errors")).as("GraphQL response: %s", body).isFalse();
        assertThat(body.at("/data/stationStatus/stationId").asString()).isEqualTo(STATION);
        assertThat(body.at("/data/stationStatus/currentStatus").asString()).isEqualTo("ONLINE");
    }

    private void assertMembershipDenied(ConfigurableApplicationContext context, String token) throws Exception {
        HttpResponse<String> response = graphQl(context, token, """
                { stationStatus(stationId: "%s", organizationId: "%s") { stationId } }
                """.formatted(STATION, ORG));
        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(response.body()).doesNotContain(STATION, token);
    }

    private HttpResponse<String> graphQl(
            ConfigurableApplicationContext context,
            String token,
            String query
    ) throws Exception {
        int port = ((ServletWebServerApplicationContext) context).getWebServer().getPort();
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/graphql"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token)
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(Map.of("query", query))))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private String signed() throws Exception {
        var claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience(AUDIENCE)
                .subject(SUBJECT)
                .expirationTime(Date.from(Instant.now().plusSeconds(300)))
                .claim("typ", "Bearer")
                .claim("org_id", ORG)
                .build();
        var token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("trusted").build(), claims);
        token.sign(new RSASSASigner(trusted));
        return token.serialize();
    }

    private ConfigurableApplicationContext startInstance(
            String applicationName,
            int port,
            String jwksUri,
            String stationBase
    ) {
        return new SpringApplicationBuilder(OperationsServiceApplication.class)
                .run(
                        "--spring.application.name=" + applicationName,
                        "--server.port=" + port,
                        "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                        "--spring.datasource.username=" + POSTGRES.getUsername(),
                        "--spring.datasource.password=" + POSTGRES.getPassword(),
                        "--spring.kafka.bootstrap-servers=127.0.0.1:1",
                        "--spring.kafka.listener.auto-startup=false",
                        "--voltgrid.security.require-auth=true",
                        "--voltgrid.security.jwt.issuer=" + ISSUER,
                        "--voltgrid.security.jwt.audience=" + AUDIENCE,
                        "--voltgrid.security.jwt.jwk-set-uri=" + jwksUri,
                        "--voltgrid.station-access-base-url=" + stationBase,
                        "--management.otlp.metrics.export.enabled=false",
                        "--management.endpoints.web.exposure.include=health"
                );
    }

    private static int freePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
