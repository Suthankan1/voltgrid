package com.voltgrid.operations.api.security;

import com.voltgrid.operations.PostgresTestConfiguration;
import com.voltgrid.operations.projection.station.StationStatusProjectionEntity;
import com.voltgrid.operations.projection.station.StationStatusProjectionRepository;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.util.Base64URL;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.json.JsonMapper;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "voltgrid.security.require-auth=true",
        "voltgrid.operations.ticket-cursor-key=",
        "server.tomcat.threads.max=1",
        "server.tomcat.threads.min-spare=1",
        "debug=false",
        "management.otlp.metrics.export.enabled=false",
        "spring.kafka.listener.auto-startup=false"
})
@Import({PostgresTestConfiguration.class, OperationsJwtHttpAcceptanceTests.RequestProbes.class})
@DirtiesContext
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Execution(ExecutionMode.SAME_THREAD)
@Tag("integration")
class OperationsJwtHttpAcceptanceTests {

    private static final String ISSUER = "https://issuer.example.test/realms/http-acceptance";
    private static final String AUDIENCE = "voltgrid-http-acceptance";
    private static final String SUBJECT = "jwt-http-operator";
    private static final String ORG = "jwt-http-org";
    private static final String RESOURCE = "jwt-http-station";
    private static final String QUERY =
            "{\"query\": \"{ stationStatus(stationId: \\\"jwt-http-station\\\", organizationId: \\\"jwt-http-org\\\") { stationId currentStatus } }\"}";
    private static HttpServer issuerServer;
    private static RSAKey trusted;
    private static RSAKey untrusted;
    private static final AtomicInteger alternateKeyRequests = new AtomicInteger();
    private static final AtomicInteger downstreamRequests = new AtomicInteger();
    private static final AtomicInteger stationAccessStatus = new AtomicInteger(200);
    private static final AtomicReference<String> stationRole = new AtomicReference<>("OPERATOR");
    private static final AtomicReference<String> stationOrganization = new AtomicReference<>(ORG);
    private static final AtomicInteger deniedAuditRequests = new AtomicInteger();
    private static final AtomicReference<CountDownLatch> delayedStationAccess = new AtomicReference<>();
    private static final BlockingQueue<Boolean> clearedContexts = new LinkedBlockingQueue<>();
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @DynamicPropertySource
    static void configureIssuer(DynamicPropertyRegistry registry) throws Exception {
        trusted = new RSAKeyGenerator(2048).keyID("trusted").generate();
        untrusted = new RSAKeyGenerator(2048).keyID("untrusted").generate();
        issuerServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        publish("/jwks", trusted);
        publish("/alternate-jwks", untrusted);
        issuerServer.createContext("/api/operator/organization-access", exchange -> {
            try (exchange) {
                stationAccessRequests.incrementAndGet();
                String header = exchange.getRequestHeaders().getFirst("Authorization");
                boolean member = false;
                if ("GET".equals(exchange.getRequestMethod()) && ("organizationId=" + ORG)
                        .equals(exchange.getRequestURI().getRawQuery()) && header != null && header.startsWith("Bearer ")) {
                    try {
                        // This fixture represents only Station's membership lookup. Operations authenticates first.
                        member = SUBJECT.equals(SignedJWT.parse(header.substring(7)).getJWTClaimsSet().getSubject());
                    } catch (java.text.ParseException ignored) {
                        // Deny requests that lack a parseable fixture identity.
                    }
                }
                var delay = delayedStationAccess.get();
                if (delay != null) {
                    try {
                        delay.await(8, TimeUnit.SECONDS);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                    }
                }
                int status = member ? stationAccessStatus.get() : 403;
                if (status == 200) {
                    byte[] body = JSON.writeValueAsBytes(Map.of("organizationId", stationOrganization.get(),
                            "role", stationRole.get()));
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(status, body.length);
                    exchange.getResponseBody().write(body);
                } else {
                    exchange.sendResponseHeaders(status, -1);
                }
            }
        });
        issuerServer.createContext("/api/operator/denied-audit", exchange -> {
            try (exchange) {
                deniedAuditRequests.incrementAndGet();
                String header = exchange.getRequestHeaders().getFirst("Authorization");
                int status = "POST".equals(exchange.getRequestMethod())
                        && header != null && header.startsWith("Bearer ")
                        ? 202
                        : 401;
                exchange.sendResponseHeaders(status, -1);
            }
        });
        issuerServer.start();
        registry.add("voltgrid.security.jwt.issuer", () -> ISSUER);
        registry.add("voltgrid.security.jwt.audience", () -> AUDIENCE);
        registry.add("voltgrid.security.jwt.jwk-set-uri", () -> issuerUri("/jwks"));
        registry.add("voltgrid.station-access-base-url", () -> issuerUri(""));
    }

    private static void publish(String path, RSAKey key) {
        byte[] body = new JWKSet(key.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
        issuerServer.createContext(path, exchange -> {
            try (exchange) {
                if (path.equals("/alternate-jwks")) {
                    alternateKeyRequests.incrementAndGet();
                }
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
    }

    private static String issuerUri(String path) {
        return "http://127.0.0.1:" + issuerServer.getAddress().getPort() + path;
    }

    @AfterAll
    void closeFixtures() {
        client.close();
        if (issuerServer != null) {
            issuerServer.stop(0);
        }
    }

    private static final AtomicInteger stationAccessRequests = new AtomicInteger();

    @BeforeAll
    void seed(@Autowired StationStatusProjectionRepository projections) {
        Instant now = Instant.now();
        projections.save(new StationStatusProjectionEntity(RESOURCE, ORG, "ONLINE", UUID.randomUUID(), now, now));
        projections.save(new StationStatusProjectionEntity(
                "jwt-http-foreign", "jwt-http-other-org", "OFFLINE", UUID.randomUUID(), now, now));
    }

    @Test
    void jwt01ValidRs256ReturnsProtectedData() throws Exception {
        assertAuthorized(signed(claims().build()));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Rejection.class)
    void jwt02Through24RejectAtAuthenticationBoundary(Rejection rejection) throws Exception {
        assertRejected(rejection.header(), rejection.reason);
        assertThat(alternateKeyRequests.get()).isZero();
    }

    @Test
    void jwt25And26IsolateConsecutiveRequests() throws Exception {
        String valid = signed(claims().build());
        assertAuthorized(valid);
        assertRejected(null, "MISSING_BEARER_TOKEN");
        assertRejected("Bearer invalid-token", "INVALID_BEARER_TOKEN");
        assertAuthorized(valid);
    }

    @Test
    void acceptsTimestampClaimsWithinConfiguredSkew() throws Exception {
        Instant now = Instant.now();
        assertAuthorized(signed(claims().expirationTime(Date.from(now.minusSeconds(5))).build()));
        assertAuthorized(signed(claims().notBeforeTime(Date.from(Instant.now().plusSeconds(15))).build()));
    }

    @Test
    void checksCurrentMembershipOnEverySignedRequestAndBoundsStationFailures() throws Exception {
        String token = signed(claims().build());
        assertAuthorized(token);

        try {
            for (int status : new int[] {403, 503}) {
                stationAccessStatus.set(status);
                assertMembershipDenied(token);
            }

            stationAccessStatus.set(200);
            var release = new CountDownLatch(1);
            delayedStationAccess.set(release);
            try {
                long started = System.nanoTime();
                assertMembershipDenied(token);
                assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofSeconds(5));
            } finally {
                delayedStationAccess.set(null);
                release.countDown();
            }

            assertAuthorized(token);
        } finally {
            stationAccessStatus.set(200);
        }
    }

    @Test
    void usesCurrentOrganizationRoleForMutationAndAuditsDenial() throws Exception {
        String token = signed(claims().claim("roles", List.of("ORG_ADMIN")).build());
        String mutation = JSON.writeValueAsString(Map.of("query", """
                mutation {
                  upsertFraudRiskRule(input: {
                    ruleKey: "jwt-http-rule", signalType: DUPLICATE_PAYMENT, explanationTemplate: "Review duplicate"
                  }) { ruleKey }
                }
                """));
        try {
            stationRole.set("ORG_ADMIN");
            var allowed = request("Bearer " + token, mutation);
            assertThat(allowed.statusCode()).isEqualTo(200);
            assertThat(JSON.readTree(allowed.body()).at("/data/upsertFraudRiskRule/ruleKey").asString())
                    .isEqualTo("jwt-http-rule");

            stationRole.set("FINANCE");
            int deniedBefore = deniedAuditRequests.get();
            var denied = request("Bearer " + token, mutation);
            assertThat(denied.statusCode()).isEqualTo(200);
            var body = JSON.readTree(denied.body());
            assertThat(body.at("/errors/0/extensions/code").asString()).isEqualTo("OPERATIONS_PERMISSION_DENIED");
            assertThat(body.at("/data").isNull()).isTrue();
            assertThat(deniedAuditRequests.get()).isEqualTo(deniedBefore + 1);
            assertAuthorized(token);
        } finally {
            stationRole.set("OPERATOR");
        }
    }

    @Test
    void ticketConnectionRequiresCurrentTicketReadPermissionBeforeExposingConfiguration() throws Exception {
        assertPermissionBeforeCursorConfiguration("operationalTicketConnection", "FINANCE", "SUPPORT", "TICKET_CURSOR_UNCONFIGURED");
    }

    @Test
    void outboxConnectionRequiresNotificationReadPermissionBeforeExposingConfiguration() throws Exception {
        assertPermissionBeforeCursorConfiguration("notificationOutboxConnection", "TECHNICIAN", "SUPPORT", "NOTIFICATION_OUTBOX_CURSOR_UNCONFIGURED");
    }

    @Test
    void maintenanceConnectionRequiresMaintenanceReadPermissionBeforeExposingConfiguration() throws Exception {
        assertPermissionBeforeCursorConfiguration("maintenanceAnomalyAlertConnection", "SUPPORT", "TECHNICIAN",
                "MAINTENANCE_ALERT_CURSOR_UNCONFIGURED");
    }

    @Test
    void slaConnectionRequiresSlaReadPermissionBeforeExposingConfiguration() throws Exception {
        assertPermissionBeforeCursorConfiguration("slaMetricConnection", "SITE_HOST", "FINANCE", "SLA_METRIC_CURSOR_UNCONFIGURED");
    }

    @Test
    void fraudQueueConnectionRequiresCurrentFraudReadPermissionBeforeExposingConfiguration() throws Exception {
        assertPermissionBeforeCursorConfiguration("fraudRiskQueueConnection", "SUPPORT", "FINANCE",
                "FRAUD_RISK_QUEUE_CURSOR_UNCONFIGURED");
    }

    private void assertPermissionBeforeCursorConfiguration(String field, String disallowedRole, String allowedRole,
                                                           String expectedCode) throws Exception {
        String token = signed(claims().build());
        String query = JSON.writeValueAsString(Map.of("query", "{ " + field + " { nodes { id } } }"));
        try {
            stationRole.set(disallowedRole);
            var denied = JSON.readTree(request("Bearer " + token, query).body());
            assertThat(denied.at("/errors/0/extensions/code").asString()).isEqualTo("OPERATIONS_PERMISSION_DENIED");
            stationRole.set(allowedRole);
            var unavailable = JSON.readTree(request("Bearer " + token, query).body());
            assertThat(unavailable.at("/errors/0/extensions/code").asString()).isEqualTo(expectedCode);
        } finally {
            stationRole.set("OPERATOR");
        }
    }

    @Test
    void rejectsUnknownRoleAndMismatchedTenantFromStation() throws Exception {
        String token = signed(claims().build());
        try {
            stationRole.set("UNKNOWN");
            assertMembershipDenied(token);
            stationRole.set("OPERATOR");
            stationOrganization.set("other-org");
            assertMembershipDenied(token);
        } finally {
            stationRole.set("OPERATOR");
            stationOrganization.set(ORG);
        }
    }

    @Test
    void aliasesAndProjectionPagesStayScopedToTheAuthorizedOrganization() throws Exception {
        String token = signed(claims().build());
        var response = request("Bearer " + token, JSON.writeValueAsString(Map.of("query", """
                {
                    own: stationStatus(stationId: "jwt-http-station") { stationId }
                    foreign: stationStatus(stationId: "jwt-http-foreign") { stationId }
                    page: stationStatuses(first: 10) { edges { node { stationId } } }
                }
                """)));
        assertThat(response.statusCode()).isEqualTo(200);
        var body = JSON.readTree(response.body());
        assertThat(body.has("errors")).isFalse();
        assertThat(body.at("/data/own/stationId").asString()).isEqualTo(RESOURCE);
        assertThat(body.at("/data/foreign").isNull()).isTrue();
        assertThat(body.at("/data/page/edges").size()).isEqualTo(1);
        assertThat(body.at("/data/page/edges/0/node/stationId").asString()).isEqualTo(RESOURCE);
    }

    @Test
    void foreignOrganizationArgumentIsDeniedAndForwardedToStationDeniedAudit() throws Exception {
        String token = signed(claims().build());
        int deniedBefore = deniedAuditRequests.get();
        var response = request("Bearer " + token, JSON.writeValueAsString(Map.of("query", """
                {
                  stationStatus(stationId: "jwt-http-foreign", organizationId: "jwt-http-other-org") {
                    stationId
                  }
                }
                """)));
        assertThat(response.statusCode()).isIn(200, 403);
        var body = JSON.readTree(response.body());
        assertThat(body.has("errors") || response.statusCode() == 403).isTrue();
        assertThat(body.at("/data/stationStatus").isNull() || body.at("/data").isNull()).isTrue();
        assertThat(deniedAuditRequests.get()).isEqualTo(deniedBefore + 1);
    }

    private void assertMembershipDenied(String token) throws Exception {
        int downstreamBefore = downstreamRequests.get();
        int accessBefore = stationAccessRequests.get();
        var response = request("Bearer " + token);
        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(response.body()).doesNotContain(RESOURCE, token);
        assertThat(downstreamRequests.get()).isEqualTo(downstreamBefore);
        assertThat(stationAccessRequests.get()).isEqualTo(accessBefore + 1);
    }

    private void assertAuthorized(String token) throws Exception {
        int downstreamBefore = downstreamRequests.get();
        int accessBefore = stationAccessRequests.get();
        var response = request("Bearer " + token);
        assertThat(response.statusCode()).isEqualTo(200);
        var body = JSON.readTree(response.body());
        assertThat(body.has("errors")).as("GraphQL response: %s", body).isFalse();
        assertThat(body.at("/data/stationStatus/stationId").asString()).isEqualTo(RESOURCE);
        assertThat(body.at("/data/stationStatus/currentStatus").asString()).isEqualTo("ONLINE");
        assertThat(downstreamRequests.get()).isEqualTo(downstreamBefore + 1);
        assertThat(stationAccessRequests.get()).isEqualTo(accessBefore + 1);
    }

    private void assertRejected(String authorization, String reason) throws Exception {
        int downstreamBefore = downstreamRequests.get();
        int accessBefore = stationAccessRequests.get();
        var response = request(authorization);
        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(
                value -> assertThat(value).startsWith("application/json"));
        String message = reason.equals("MISSING_BEARER_TOKEN")
                ? "Authentication required: missing Bearer token" : "Invalid or expired Bearer token";
        // Exact equality also rules out protected data and token contents in the response.
        assertThat(JSON.readTree(response.body())).isEqualTo(JSON.readTree("""
                {"errors":[{"message":"%s","extensions":{"code":"UNAUTHORIZED","reason":"%s"}}]}
                """.formatted(message, reason)));
        assertThat(downstreamRequests.get()).isEqualTo(downstreamBefore);
        assertThat(stationAccessRequests.get()).isEqualTo(accessBefore);
    }

    private HttpResponse<String> request(String authorization) throws Exception {
        return request(authorization, QUERY);
    }

    private HttpResponse<String> request(String authorization, String body) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/graphql"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (authorization != null) {
            builder.header("Authorization", authorization);
        }
        var response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        assertThat(clearedContexts.poll(5, TimeUnit.SECONDS))
                .as("servlet thread has no identity before or after the production filter").isTrue();
        return response;
    }

    private static JWTClaimsSet.Builder claims() {
        return new JWTClaimsSet.Builder().issuer(ISSUER).audience(AUDIENCE).subject(SUBJECT)
                .expirationTime(Date.from(Instant.now().plusSeconds(300)))
                .claim("typ", "Bearer").claim("org_id", ORG);
    }

    private static String signed(JWTClaimsSet claims) throws Exception {
        return signed(claims, new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("trusted").build(), trusted);
    }

    private static String signed(JWTClaimsSet claims, JWSHeader header, RSAKey key) throws Exception {
        var token = new SignedJWT(header, claims);
        token.sign(new RSASSASigner(key));
        return token.serialize();
    }

    enum Rejection {
        JWT_02_MISSING_HEADER("MISSING_BEARER_TOKEN"),
        JWT_03_EMPTY_CREDENTIAL("MISSING_BEARER_TOKEN"),
        JWT_04_MALFORMED,
        JWT_05_BAD_SIGNATURE,
        JWT_06_MODIFIED_PAYLOAD,
        JWT_07_UNSIGNED,
        JWT_08_UNTRUSTED_KEY,
        JWT_09_WRONG_ISSUER,
        JWT_10_MISSING_ISSUER,
        JWT_11_WRONG_AUDIENCE,
        JWT_12_MISSING_AUDIENCE,
        JWT_13_EXPIRED,
        JWT_14_MISSING_EXPIRATION,
        JWT_15_PREMATURE,
        JWT_16_MISSING_SUBJECT,
        JWT_17_BLANK_SUBJECT,
        JWT_18_HS256,
        JWT_19_RS512,
        JWT_20_UNKNOWN_KEY_ID,
        JWT_21_ID_TOKEN,
        JWT_22_REFRESH_TOKEN,
        JWT_23_MISSING_TOKEN_TYPE,
        JWT_24_HISTORICAL_DEV_TOKEN;

        private final String reason;

        Rejection() {
            this("INVALID_BEARER_TOKEN");
        }

        Rejection(String reason) {
            this.reason = reason;
        }

        String header() throws Exception {
            var valid = claims();
            return switch (this) {
                case JWT_02_MISSING_HEADER -> null;
                case JWT_03_EMPTY_CREDENTIAL -> "Bearer ";
                case JWT_04_MALFORMED -> bearer("invalid-token");
                case JWT_05_BAD_SIGNATURE -> bearer(signed(valid.build(),
                        new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("trusted").build(), untrusted));
                case JWT_06_MODIFIED_PAYLOAD -> {
                    var original = SignedJWT.parse(signed(valid.build()));
                    var modified = new JWTClaimsSet.Builder(original.getJWTClaimsSet())
                            .claim("email", "changed@example.test").build();
                    yield bearer(original.getHeader().toBase64URL() + "."
                            + Base64URL.encode(modified.toString()) + "." + original.getSignature());
                }
                case JWT_07_UNSIGNED -> bearer(new PlainJWT(valid.build()).serialize());
                case JWT_08_UNTRUSTED_KEY -> bearer(signed(valid.build(),
                        new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("untrusted")
                                .jwkURL(URI.create(issuerUri("/alternate-jwks")))
                                .jwk(untrusted.toPublicJWK()).build(), untrusted));
                case JWT_09_WRONG_ISSUER -> bearer(signed(valid.issuer("https://wrong.example.test").build()));
                case JWT_10_MISSING_ISSUER -> bearer(signed(valid.issuer(null).build()));
                case JWT_11_WRONG_AUDIENCE -> bearer(signed(valid.audience("wrong-api").build()));
                case JWT_12_MISSING_AUDIENCE -> bearer(signed(valid.audience((String) null).build()));
                case JWT_13_EXPIRED -> bearer(signed(valid.expirationTime(Date.from(Instant.now().minusSeconds(120))).build()));
                case JWT_14_MISSING_EXPIRATION -> bearer(signed(valid.expirationTime(null).build()));
                case JWT_15_PREMATURE -> bearer(signed(valid.notBeforeTime(Date.from(Instant.now().plusSeconds(120))).build()));
                case JWT_16_MISSING_SUBJECT -> bearer(signed(valid.subject(null).build()));
                case JWT_17_BLANK_SUBJECT -> bearer(signed(valid.subject(" ").build()));
                case JWT_18_HS256 -> {
                    byte[] key = new byte[32];
                    new SecureRandom().nextBytes(key);
                    var token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.HS256).keyID("trusted").build(),
                            valid.build());
                    token.sign(new MACSigner(key));
                    yield bearer(token.serialize());
                }
                case JWT_19_RS512 -> bearer(signed(valid.build(),
                        new JWSHeader.Builder(JWSAlgorithm.RS512).keyID("trusted").build(), trusted));
                case JWT_20_UNKNOWN_KEY_ID -> bearer(signed(valid.build(),
                        new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("unknown").build(), trusted));
                case JWT_21_ID_TOKEN -> bearer(signed(valid.claim("typ", "ID").build()));
                case JWT_22_REFRESH_TOKEN -> bearer(signed(valid.claim("typ", "Refresh").build()));
                case JWT_23_MISSING_TOKEN_TYPE -> bearer(signed(valid.claim("typ", null).build()));
                case JWT_24_HISTORICAL_DEV_TOKEN -> bearer("voltgrid-dev-token");
            };
        }

        private static String bearer(String token) {
            return "Bearer " + token;
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class RequestProbes {

        @Bean
        FilterRegistrationBean<jakarta.servlet.Filter> contextProbe() {
            var registration = new FilterRegistrationBean<jakarta.servlet.Filter>((request, response, chain) -> {
                boolean anonymousOnEntry = SecurityContext.get() == null;
                try {
                    chain.doFilter(request, response);
                } finally {
                    clearedContexts.add(anonymousOnEntry && SecurityContext.get() == null);
                }
            });
            registration.setOrder(0);
            registration.addUrlPatterns("/graphql");
            return registration;
        }

        @Bean
        FilterRegistrationBean<jakarta.servlet.Filter> downstreamProbe() {
            var registration = new FilterRegistrationBean<jakarta.servlet.Filter>((request, response, chain) -> {
                downstreamRequests.incrementAndGet();
                chain.doFilter(request, response);
            });
            registration.setOrder(2);
            registration.addUrlPatterns("/graphql");
            return registration;
        }

    }
}
