package com.voltgrid.station.api.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import com.voltgrid.station.StationServiceApplication;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationMembershipEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationMembershipJpaRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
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

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Membership revocation across independent Station Service Spring contexts.
 * Revoke on instance A; the same unexpired bearer is denied on instance B
 * (GraphQL and organization-access) because membership is read from shared PostgreSQL.
 */
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DualContextMembershipRevocationIntegrationTests {

    private static final String ISSUER = "https://issuer.example.test/realms/dual-membership";
    private static final String AUDIENCE = "voltgrid-dual-membership";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6")
            .withDatabaseName("voltgrid_station")
            .withUsername("voltgrid")
            .withPassword("voltgrid_dev");

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.2.1");

    private HttpServer issuerServer;
    private RSAKey trusted;
    private ConfigurableApplicationContext instanceA;
    private ConfigurableApplicationContext instanceB;
    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @BeforeAll
    void startIndependentInstances() throws Exception {
        trusted = new RSAKeyGenerator(2048).keyID("trusted").generate();
        issuerServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        byte[] jwks = new JWKSet(trusted.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
        issuerServer.createContext("/jwks", exchange -> {
            try (exchange) {
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, jwks.length);
                exchange.getResponseBody().write(jwks);
            }
        });
        issuerServer.start();
        String jwksUri = "http://127.0.0.1:" + issuerServer.getAddress().getPort() + "/jwks";

        instanceA = startInstance("station-membership-a", freePort(), jwksUri);
        instanceB = startInstance("station-membership-b", freePort(), jwksUri);
        assertThat(instanceA).isNotSameAs(instanceB);
    }

    @AfterAll
    void stopIndependentInstances() {
        if (instanceB != null) {
            instanceB.close();
        }
        if (instanceA != null) {
            instanceA.close();
        }
        if (issuerServer != null) {
            issuerServer.stop(0);
        }
        client.close();
    }

    @Test
    void revokeOnInstanceADeniesSameTokenOnInstanceB() throws Exception {
        Fixture fixture = seed("revoke");
        String ownerToken = signed(fixture.owner(), fixture.org());
        String operatorToken = signed(fixture.operator(), fixture.org());

        JsonNode allowedOnA = graphQl(instanceA, operatorToken, stationQuery(fixture));
        assertThat(allowedOnA.has("errors")).isFalse();
        assertThat(allowedOnA.at("/data/station/id").asString()).isEqualTo(fixture.station());

        JsonNode allowedOnB = graphQl(instanceB, operatorToken, stationQuery(fixture));
        assertThat(allowedOnB.has("errors")).isFalse();
        assertThat(allowedOnB.at("/data/station/id").asString()).isEqualTo(fixture.station());

        assertThat(organizationAccess(instanceA, operatorToken, fixture.org()).statusCode()).isEqualTo(200);
        assertThat(organizationAccess(instanceB, operatorToken, fixture.org()).statusCode()).isEqualTo(200);

        JsonNode revoked = graphQl(instanceA, ownerToken, """
                mutation {
                  revokeMember(organizationId: "%s", userId: "%s")
                }
                """.formatted(fixture.org(), fixture.operator()));
        assertThat(revoked.at("/data/revokeMember").asBoolean()).isTrue();

        // Same unexpired bearer must fail on the peer instance that never handled the mutation.
        JsonNode deniedOnB = graphQl(instanceB, operatorToken, stationQuery(fixture));
        assertThat(deniedOnB.has("errors")).isTrue();
        assertThat(deniedOnB.at("/data/station").isNull()).isTrue();
        assertThat(organizationAccess(instanceB, operatorToken, fixture.org()).statusCode()).isEqualTo(403);

        JsonNode deniedOnA = graphQl(instanceA, operatorToken, stationQuery(fixture));
        assertThat(deniedOnA.has("errors")).isTrue();
        assertThat(organizationAccess(instanceA, operatorToken, fixture.org()).statusCode()).isEqualTo(403);

        // Owner retains access on both contexts after the revoke.
        assertThat(graphQl(instanceB, ownerToken, stationQuery(fixture)).at("/data/station/id").asString())
                .isEqualTo(fixture.station());
        assertThat(organizationAccess(instanceB, ownerToken, fixture.org()).statusCode()).isEqualTo(200);
    }

    @Test
    void downgradeOnInstanceAIsVisibleOnInstanceBWithoutRestart() throws Exception {
        Fixture fixture = seed("downgrade");
        String ownerToken = signed(fixture.owner(), fixture.org());
        String operatorToken = signed(fixture.operator(), fixture.org());

        JsonNode createAllowed = graphQl(instanceB, operatorToken, """
                mutation {
                  createSite(input: {id: "%s-site", organizationId: "%s", name: "Site"}) { id }
                }
                """.formatted(fixture.prefix(), fixture.org()));
        assertThat(createAllowed.has("errors")).isFalse();

        JsonNode downgrade = graphQl(instanceA, ownerToken, """
                mutation {
                  updateMemberRole(organizationId: "%s", userId: "%s", role: "SUPPORT") { role }
                }
                """.formatted(fixture.org(), fixture.operator()));
        assertThat(downgrade.at("/data/updateMemberRole/role").asString()).isEqualTo("SUPPORT");

        JsonNode createDenied = graphQl(instanceB, operatorToken, """
                mutation {
                  createSite(input: {id: "%s-denied", organizationId: "%s", name: "Denied"}) { id }
                }
                """.formatted(fixture.prefix(), fixture.org()));
        assertThat(createDenied.has("errors")).isTrue();

        JsonNode stillReadable = graphQl(instanceB, operatorToken, stationQuery(fixture));
        assertThat(stillReadable.at("/data/station/id").asString()).isEqualTo(fixture.station());
    }

    private Fixture seed(String label) {
        String prefix = "dual-" + label + "-" + UUID.randomUUID().toString().substring(0, 8);
        String org = prefix + "-org";
        String owner = prefix + "-owner";
        String operator = prefix + "-operator";
        String station = prefix + "-station";

        instanceA.getBean(OrganizationJpaRepository.class)
                .save(new OrganizationEntity(org, "Dual Revocation Org", "ACTIVE"));
        OrganizationMembershipJpaRepository memberships = instanceA.getBean(OrganizationMembershipJpaRepository.class);
        memberships.save(new OrganizationMembershipEntity(
                prefix + "-m-owner", org, owner, "owner@example.test", "ORG_OWNER", "ACTIVE"));
        memberships.save(new OrganizationMembershipEntity(
                prefix + "-m-operator", org, operator, "operator@example.test", "ORG_ADMIN", "ACTIVE"));
        instanceA.getBean(ChargingStationJpaRepository.class).save(new ChargingStationEntity(
                station, "Dual Revocation Station", StationStatus.ONLINE, null, org, null));
        return new Fixture(prefix, org, owner, operator, station);
    }

    private static String stationQuery(Fixture fixture) {
        return """
                { station(id: "%s", organizationId: "%s") { id } }
                """.formatted(fixture.station(), fixture.org());
    }

    private JsonNode graphQl(ConfigurableApplicationContext context, String token, String query) throws Exception {
        var response = request(context, token, JSON.writeValueAsString(Map.of("query", query)));
        assertThat(response.statusCode()).isEqualTo(200);
        return JSON.readTree(response.body());
    }

    private HttpResponse<String> organizationAccess(
            ConfigurableApplicationContext context,
            String token,
            String organizationId
    ) throws Exception {
        int port = ((ServletWebServerApplicationContext) context).getWebServer().getPort();
        var request = HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + port
                                + "/api/operator/organization-access?organizationId=" + organizationId))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + token)
                .GET()
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> request(ConfigurableApplicationContext context, String token, String body)
            throws Exception {
        int port = ((ServletWebServerApplicationContext) context).getWebServer().getPort();
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/graphql"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private String signed(String subject, String organizationId) throws Exception {
        var claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience(AUDIENCE)
                .subject(subject)
                .expirationTime(Date.from(Instant.now().plusSeconds(300)))
                .claim("typ", "Bearer")
                .claim("org_id", organizationId)
                .build();
        var token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("trusted").build(), claims);
        token.sign(new RSASSASigner(trusted));
        return token.serialize();
    }

    private record Fixture(String prefix, String org, String owner, String operator, String station) {}

    private ConfigurableApplicationContext startInstance(String applicationName, int port, String jwksUri) {
        return new SpringApplicationBuilder(StationServiceApplication.class)
                .run(
                        "--spring.application.name=" + applicationName,
                        "--server.port=" + port,
                        "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                        "--spring.datasource.username=" + POSTGRES.getUsername(),
                        "--spring.datasource.password=" + POSTGRES.getPassword(),
                        "--spring.kafka.bootstrap-servers=" + KAFKA.getBootstrapServers(),
                        "--voltgrid.kafka.outbox.relay-enabled=false",
                        "--voltgrid.security.require-auth=true",
                        "--voltgrid.security.jwt.issuer=" + ISSUER,
                        "--voltgrid.security.jwt.audience=" + AUDIENCE,
                        "--voltgrid.security.jwt.jwk-set-uri=" + jwksUri,
                        "--voltgrid.ocpp.auth-required=false",
                        "--voltgrid.ocpp.require-secure-transport=false",
                        "--spring.grpc.client.channel.authorization.ssl.enabled=false",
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
