package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.security.SecureRandom;
import java.util.Base64;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(webEnvironment = RANDOM_PORT, properties = {
        "spring.kafka.listener.auto-startup=false",
        "voltgrid.security.require-auth=false"
})
@AutoConfigureHttpGraphQlTester
@Import(PostgresTestConfiguration.class)
class OperationsCollectionBoundsIntegrationTests {

    @Autowired
    private HttpGraphQlTester graphQlTester;

    @DynamicPropertySource
    static void signingKey(DynamicPropertyRegistry registry) {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        String encoded = Base64.getEncoder().encodeToString(key);
        registry.add("voltgrid.operations.ticket-cursor-key", () -> encoded);
    }

    @BeforeAll
    static void seed(@Autowired JdbcTemplate jdbc) {
        // All rows tie on the primary sort timestamp. Two tenants share the tables.
        String rows = """
                SELECT lpad(n::text, 2, '0') AS key,
                       CASE WHEN n <= 55 THEN 'bounds-a' ELSE 'bounds-b' END AS org
                FROM generate_series(1, 56) AS series(n)
                """;
        jdbc.update("""
                INSERT INTO station_status_projections
                    (station_id, organization_id, current_status, last_event_id, status_changed_at, updated_at)
                SELECT 'bounds-station-' || lpad(n::text, 3, '0'), 'bounds-a', 'ONLINE',
                       md5('bounds-station-' || n)::uuid, '2026-01-01', '2026-01-01'
                FROM generate_series(1, 102) AS series(n)
                """);
        jdbc.update("""
                INSERT INTO operational_tickets
                    (id, organization_id, reference_code, source, severity, status, subject,
                     owner_subject_id, idempotency_key, created_at, updated_at)
                SELECT 'ticket-' || key, org, key, 'OPERATOR_REPORT', 'LOW', 'OPEN', 'test',
                       'owner', key, '2026-01-01', '2026-01-01'
                FROM (%s) AS fixture
                """.formatted(rows));
        jdbc.update("""
                INSERT INTO notification_outbox
                    (id, organization_id, recipient_subject_id, channel, event_type, idempotency_key,
                     locale, template_key, payload_redacted, status, created_at, updated_at)
                SELECT 'notice-' || key, org, 'recipient', 'EMAIL', 'SUPPORT_UPDATE', key,
                       'en', 'support', '{}', 'SKIPPED_OPT_OUT', '2026-01-01', '2026-01-01'
                FROM (%s) AS fixture
                """.formatted(rows));
        jdbc.update("""
                INSERT INTO sla_observation_windows
                    (id, organization_id, scope_type, window_start, window_end)
                SELECT 'window-' || key, org, 'TENANT', '2026-01-01', '2026-01-02'
                FROM (%s) AS fixture
                """.formatted(rows));
        jdbc.update("""
                INSERT INTO sla_metric_snapshots
                    (id, organization_id, window_id, metric_type, provenance, computed_at)
                SELECT 'metric-' || key, org, 'window-' || key, 'AVAILABILITY', '{}', '2026-01-01'
                FROM (%s) AS fixture
                """.formatted(rows));
        jdbc.update("""
                INSERT INTO maintenance_anomaly_alerts
                    (id, organization_id, station_id, rule_code, severity, evidence, created_at)
                SELECT 'alert-' || key, org, 'station', 'STALE_TELEMETRY', 'LOW', '{}', '2026-01-01'
                FROM (%s) AS fixture
                """.formatted(rows));
        jdbc.update("""
                INSERT INTO fraud_risk_rules
                    (id, organization_id, rule_key, version, signal_type, explanation_template)
                VALUES ('rule-a', 'bounds-a', 'rule', 1, 'DUPLICATE_PAYMENT', 'inspect'),
                       ('rule-b', 'bounds-b', 'rule', 1, 'DUPLICATE_PAYMENT', 'inspect')
                """);
        jdbc.update("""
                INSERT INTO fraud_risk_flags
                    (id, organization_id, rule_id, signal_type, subject_type, subject_id, operation_ref,
                     explanation, evidence_redacted, created_at)
                SELECT 'flag-' || key, org, CASE WHEN org = 'bounds-a' THEN 'rule-a' ELSE 'rule-b' END,
                       'DUPLICATE_PAYMENT', 'PAYMENT', key, key, 'test', '{}', '2026-01-01'
                FROM (%s) AS fixture
                """.formatted(rows));
    }

    @Test
    void capsTheFourLegacyCollectionsAndKeepsTenantScope() {
        String query = """
                query($org: String!) {
                  tickets: operationalTickets(organizationId: $org) { id }
                  notices: notificationOutbox(organizationId: $org) { id }
                  metrics: slaMetrics(organizationId: $org) { id }
                  alerts: maintenanceAnomalyAlerts(organizationId: $org) { id }
                }
                """;
        var firstTenant = graphQlTester.document(query).variable("org", "bounds-a").execute();
        var secondTenant = graphQlTester.document(query).variable("org", "bounds-b").execute();
        List<String> fields = List.of("tickets", "notices", "metrics", "alerts");
        List<String> prefixes = List.of("ticket-", "notice-", "metric-", "alert-");
        for (int i = 0; i < fields.size(); i++) {
            String field = fields.get(i);
            String prefix = prefixes.get(i);
            assertThat(firstTenant.path(field + "[*].id").entityList(String.class).get())
                    .containsExactlyElementsOf(expectedIds(prefix, 50));
            assertThat(secondTenant.path(field + "[*].id").entityList(String.class).get())
                    .containsExactly(prefix + "56");
        }
    }

    @Test
    void fraudQueueKeepsExistingDefaultAndClampBehavior() {
        var result = graphQlTester.document("""
                query {
                  defaults: fraudRiskQueue(organizationId: "bounds-a") { id }
                  minimum: fraudRiskQueue(organizationId: "bounds-a", first: 0) { id }
                  negative: fraudRiskQueue(organizationId: "bounds-a", first: -5) { id }
                  maximum: fraudRiskQueue(organizationId: "bounds-a", first: 2147483647) { id }
                }
                """).execute();
        assertThat(result.path("defaults[*].id").entityList(String.class).get())
                .containsExactlyElementsOf(expectedIds("flag-", 20));
        assertThat(result.path("maximum[*].id").entityList(String.class).get())
                .containsExactlyElementsOf(expectedIds("flag-", 50));
        for (String field : List.of("minimum", "negative")) {
            assertThat(result.path(field + "[*].id").entityList(String.class).get()).containsExactly("flag-01");
        }
    }

    @Test
    void stationConnectionKeepsItsDefaultAndMaximumWithMoreRowsAvailable() {
        var result = graphQlTester.document("""
                query {
                  defaults: stationStatuses(organizationId: "bounds-a") {
                    edges { node { stationId } }
                    pageInfo { hasNextPage }
                  }
                  maximum: stationStatuses(organizationId: "bounds-a", first: 100) {
                    edges { node { stationId } }
                    pageInfo { hasNextPage }
                  }
                }
                """).execute();
        result.path("defaults.edges").entityList(Object.class).hasSize(20);
        result.path("maximum.edges").entityList(Object.class).hasSize(100);
        result.path("defaults.pageInfo.hasNextPage").entity(Boolean.class).isEqualTo(true);
        result.path("maximum.pageInfo.hasNextPage").entity(Boolean.class).isEqualTo(true);
    }

    @Test
    void rejectsCombinedListWorkBeforeReachingTheAliasLimit() {
        String fields = IntStream.range(0, 16)
                .mapToObj(i -> "list" + i + ": operationalTickets(organizationId: \"bounds-a\") { id }")
                .collect(Collectors.joining("\n"));
        graphQlTester.document("query { " + fields + " }").execute().errors()
                .expect(error -> error.getMessage().contains("maximum query complexity exceeded"))
                .verify();
    }

    private static final String TICKETS = "operationalTicketConnection";
    private static final String NOTICES = "notificationOutboxConnection";
    private static final String RISK_QUEUE = "fraudRiskQueueConnection";
    private static final String METRICS = "slaMetricConnection";
    private static final String ALERTS = "maintenanceAnomalyAlertConnection";

    private static String pageQuery(String field) {
        return """
                query($org: String!, $count: Int! = 20, $after: String) {
                    page: %s(organizationId: $org, first: $count, after: $after) {
                        nodes { id }
                        pageInfo { hasNextPage endCursor }
                    }
                }
                """.formatted(field);
    }

    @ParameterizedTest
    @CsvSource({
            "operationalTicketConnection,ticket-,operational ticket",
            "notificationOutboxConnection,notice-,notification outbox",
            "maintenanceAnomalyAlertConnection,alert-,maintenance alert",
            "slaMetricConnection,metric-,sla metric",
            "fraudRiskQueueConnection,flag-,fraud risk queue"
    })
    void pagesAllTiedRowsAndRejectsInvalidOrForeignCursors(String field, String prefix, String label) {
        String query = pageQuery(field);
        var first = graphQlTester.document(query).variable("org", "bounds-a")
                .variable("count", 50).execute();
        assertThat(first.path("page.nodes[*].id").entityList(String.class).get())
                .containsExactlyElementsOf(expectedIds(prefix, 50));
        first.path("page.pageInfo.hasNextPage").entity(Boolean.class).isEqualTo(true);
        String cursor = first.path("page.pageInfo.endCursor").entity(String.class).get();
        var last = graphQlTester.document(query).variable("org", "bounds-a").variable("after", cursor).execute();
        last.path("page.nodes[*].id").entityList(String.class)
                .containsExactly(prefix + "51", prefix + "52", prefix + "53", prefix + "54", prefix + "55");
        last.path("page.pageInfo.hasNextPage").entity(Boolean.class).isEqualTo(false);
        String endCursor = last.path("page.pageInfo.endCursor").entity(String.class).get();
        var beyond = graphQlTester.document(query).variable("org", "bounds-a").variable("after", endCursor).execute();
        beyond.path("page.nodes").entityList(Object.class).hasSize(0);
        beyond.path("page.pageInfo.endCursor").valueIsNull();

        String errorMessage = "Invalid " + label + " cursor";
        graphQlTester.document(query).variable("org", "bounds-b").variable("after", cursor)
                .execute().errors().expect(error -> error.getMessage().equals(errorMessage)).verify();
        for (String otherField : List.of(TICKETS, NOTICES, ALERTS, METRICS, RISK_QUEUE)) {
            if (otherField.equals(field)) continue;
            String otherCursor = graphQlTester.document(pageQuery(otherField)).variable("org", "bounds-a")
                    .execute().path("page.pageInfo.endCursor").entity(String.class).get();
            graphQlTester.document(query).variable("org", "bounds-a").variable("after", otherCursor)
                    .execute().errors().expect(error -> error.getMessage().equals(errorMessage)).verify();
        }
        for (String invalid : List.of("", "not-a-cursor", cursor + "A", "x".repeat(513))) {
            graphQlTester.document(query).variable("org", "bounds-a").variable("after", invalid)
                    .execute().errors().expect(error -> error.getMessage().equals(errorMessage)).verify();
        }
    }

    @ParameterizedTest
    @CsvSource({
            "operationalTicketConnection,Ticket",
            "notificationOutboxConnection,Notification outbox",
            "maintenanceAnomalyAlertConnection,Maintenance alert",
            "slaMetricConnection,SLA metric",
            "fraudRiskQueueConnection,Fraud risk queue"
    })
    void connectionsEnforcePageSizeAndComplexity(String field, String label) {
        graphQlTester.document("{ page: " + field + "(organizationId: \"bounds-a\") { nodes { id } } }")
                .execute().path("page.nodes").entityList(Object.class).hasSize(20);
        for (int size : List.of(-1, 0, 51)) {
            graphQlTester.document(pageQuery(field)).variable("org", "bounds-a").variable("count", size).execute()
                    .errors().expect(error -> error.getMessage().contains(label + " page size")).verify();
        }
        String fields = IntStream.range(0, 16)
                .mapToObj(i -> "p" + i + ": " + field + "(organizationId: \"bounds-a\", first: 50) { nodes { id } }")
                .collect(Collectors.joining("\n"));
        graphQlTester.document("query { " + fields + " }").execute().errors()
                .expect(error -> error.getMessage().contains("maximum query complexity exceeded")).verify();
    }

    @Test
    void outboxKeepsItsCreatedOrderWhenDeliveryChangesAndNewNoticesArrive(@Autowired JdbcTemplate jdbc) {
        String insert = """
                INSERT INTO notification_outbox(id,organization_id,recipient_subject_id,channel,event_type,
                       idempotency_key,locale,template_key,payload_redacted,status,created_at,updated_at)
                VALUES (?, 'changing-notices', 'recipient', 'EMAIL', 'SUPPORT_UPDATE', ?,
                        'en', 'support', '{}', 'SKIPPED_OPT_OUT', ?::timestamptz, ?::timestamptz)
                """;
        String anchor = "2026-01-01T00:00:01.000002Z";
        String older = "2026-01-01T00:00:01.000001Z";
        jdbc.update(insert, "notice-anchor", "anchor", anchor, anchor);
        jdbc.update(insert, "notice-older", "older", older, older);
        var first = graphQlTester.document(pageQuery(NOTICES)).variable("org", "changing-notices")
                .variable("count", 1).execute();
        first.path("page.nodes[*].id").entityList(String.class).containsExactly("notice-anchor");
        String cursor = first.path("page.pageInfo.endCursor").entity(String.class).get();

        jdbc.update("UPDATE notification_outbox SET status = 'FAILED', updated_at = '2026-02-01' WHERE id = 'notice-older'");
        jdbc.update(insert, "notice-new", "new", "2026-03-01", "2026-03-01");
        var next = graphQlTester.document("""
                query($after: String!) {
                    page: notificationOutboxConnection(organizationId: "changing-notices", after: $after) {
                        nodes { id status paidProviderMode remoteDeliveryClaimed }
                        pageInfo { hasNextPage }
                    }
                }
                """).variable("after", cursor).execute();
        next.path("page.nodes[*].id").entityList(String.class).containsExactly("notice-older");
        next.path("page.nodes[0].status").entity(String.class).isEqualTo("FAILED");
        next.path("page.nodes[0].paidProviderMode").entity(String.class).isEqualTo("DISABLED");
        next.path("page.nodes[0].remoteDeliveryClaimed").entity(Boolean.class).isEqualTo(false);
        next.path("page.pageInfo.hasNextPage").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void reviewsKeepAlertPositionsAndNewAlertsAppearAccordingToTheirCreationTime(@Autowired JdbcTemplate jdbc) {
        String insert = """
                INSERT INTO maintenance_anomaly_alerts(id, organization_id, station_id, rule_code, severity, evidence, created_at)
                VALUES (?, 'reviewed-alerts', 'test-station', 'STALE_TELEMETRY_BURST', 'MEDIUM', 'synthetic', ?::timestamptz)
                """;
        jdbc.update(insert, "anchor-z", "2026-01-01T00:00:00.000001Z");
        jdbc.update(insert, "review-a", "2026-01-01T00:00:00.000002Z");
        var first = graphQlTester.document(pageQuery(ALERTS)).variable("org", "reviewed-alerts").variable("count", 1).execute();
        first.path("page.nodes[*].id").entityList(String.class).containsExactly("anchor-z");
        String cursor = first.path("page.pageInfo.endCursor").entity(String.class).get();

        graphQlTester.document("""
                mutation { reviewMaintenanceAnomalyAlert(input: {
                    organizationId: "reviewed-alerts", alertId: "review-a", reviewStatus: CONFIRMED
                }) { reviewStatus } }
                """).execute().path("reviewMaintenanceAnomalyAlert.reviewStatus").entity(String.class).isEqualTo("CONFIRMED");
        jdbc.update(insert, "earlier", "2026-01-01T00:00:00Z");
        jdbc.update(insert, "later", "2026-01-01T00:00:01Z");
        var page = graphQlTester.document("""
                query($after: String!) {
                    page: maintenanceAnomalyAlertConnection(organizationId: "reviewed-alerts", after: $after) {
                        nodes { id reviewStatus mode automatedShutdownAllowed }
                        pageInfo { hasNextPage }
                    }
                }
                """).variable("after", cursor).execute();
        page.path("page.nodes[*].id").entityList(String.class).containsExactly("review-a", "later");
        page.path("page.nodes[*].mode").entityList(String.class).containsExactly("SHADOW", "SHADOW");
        page.path("page.nodes[*].reviewStatus").entityList(String.class).containsExactly("CONFIRMED", "PENDING");
        page.path("page.nodes[*].automatedShutdownAllowed").entityList(Boolean.class).containsExactly(false, false);
        page.path("page.pageInfo.hasNextPage").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void liveMetricsUseTheOriginalCursorWhenASeenMetricIsRecomputed(@Autowired JdbcTemplate jdbc) {
        jdbc.update("""
                INSERT INTO sla_observation_windows(id,organization_id,scope_type,window_start,window_end)
                VALUES ('moving-window-a','recomputed-metrics','TENANT','2000-01-01','2000-01-02'),
                       ('moving-window-b','recomputed-metrics','TENANT','2000-01-01','2000-01-02')
                """);
        jdbc.update("""
                INSERT INTO sla_metric_snapshots(id,organization_id,window_id,metric_type,provenance,computed_at)
                VALUES ('metric-anchor','recomputed-metrics','moving-window-a','AVAILABILITY','empty','2000-01-02T00:00:00.000001Z'),
                       ('metric-other','recomputed-metrics','moving-window-b','AVAILABILITY','empty','2000-01-02T00:00:00.000002Z')
                """);
        var first = graphQlTester.document(pageQuery(METRICS)).variable("org", "recomputed-metrics")
                .variable("count", 1).execute();
        first.path("page.nodes[*].id").entityList(String.class).containsExactly("metric-anchor");
        String cursor = first.path("page.pageInfo.endCursor").entity(String.class).get();

        graphQlTester.document("""
                mutation { computeSlaRatioMetric(input: {
                    organizationId: "recomputed-metrics", windowId: "moving-window-a", metricType: AVAILABILITY,
                    numerator: 2, denominator: 3, provenance: "verified synthetic samples"
                }) { id } }
                """).execute().path("computeSlaRatioMetric.id").entity(String.class).isEqualTo("metric-anchor");

        var next = graphQlTester.document("""
                query($after: String!) {
                    page: slaMetricConnection(organizationId: "recomputed-metrics", after: $after) {
                        nodes { id ratioBps insufficientData provenance publicUptimeClaimAllowed }
                        pageInfo { hasNextPage }
                    }
                }
                """).variable("after", cursor).execute();
        next.path("page.nodes[*].id").entityList(String.class).containsExactly("metric-other", "metric-anchor");
        next.path("page.nodes[0].ratioBps").valueIsNull();
        next.path("page.nodes[0].insufficientData").entity(Boolean.class).isEqualTo(true);
        next.path("page.nodes[1].ratioBps").entity(Integer.class).isEqualTo(6667);
        next.path("page.nodes[1].provenance").entity(String.class).isEqualTo("verified synthetic samples");
        next.path("page.nodes[*].publicUptimeClaimAllowed").entityList(Boolean.class).containsExactly(false, false);
        next.path("page.pageInfo.hasNextPage").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void queueCursorSurvivesManualReviewAndOnlyReturnsCurrentlyQueuedFlags(@Autowired JdbcTemplate jdbc) {
        jdbc.update("""
                INSERT INTO fraud_risk_rules(id,organization_id,rule_key,version,signal_type,explanation_template)
                VALUES ('queue-rule','changing-queue','duplicate_payment',1,'DUPLICATE_PAYMENT','inspect')
                """);
        String insert = """
                INSERT INTO fraud_risk_flags(id,organization_id,rule_id,signal_type,subject_type,subject_id,
                    operation_ref,explanation,evidence_redacted,created_at)
                VALUES (?, 'changing-queue','queue-rule','DUPLICATE_PAYMENT','PAYMENT','sample',?,'inspect','{}',?::timestamptz)
                """;
        jdbc.update(insert, "queued-z", "first", "2000-01-01T00:00:00.000001Z");
        jdbc.update(insert, "queued-a", "second", "2000-01-01T00:00:00.000002Z");
        jdbc.update(insert, "queued-b", "third", "2000-01-01T00:00:00.000002Z");
        var first = graphQlTester.document(pageQuery(RISK_QUEUE)).variable("org", "changing-queue")
                .variable("count", 1).execute();
        first.path("page.nodes[*].id").entityList(String.class).containsExactly("queued-z");
        String cursor = first.path("page.pageInfo.endCursor").entity(String.class).get();

        var review = graphQlTester.document("""
                mutation {
                    anchor: reviewFraudRiskFlag(input: {organizationId: "changing-queue", flagId: "queued-z", decision: CONFIRMED}) {
                        reviewStatus adverseActionApplied
                    }
                    next: reviewFraudRiskFlag(input: {organizationId: "changing-queue", flagId: "queued-a", decision: NEEDS_MORE_INFO}) {
                        reviewStatus
                    }
                }
                """).execute();
        review.path("anchor.reviewStatus").entity(String.class).isEqualTo("CONFIRMED");
        review.path("anchor.adverseActionApplied").entity(Boolean.class).isEqualTo(false);
        review.path("next.reviewStatus").entity(String.class).isEqualTo("IN_REVIEW");
        jdbc.update(insert, "queued-earlier", "early", "2000-01-01T00:00:00Z");
        jdbc.update(insert, "queued-later", "late", "2000-01-01T00:00:01Z");

        var next = graphQlTester.document("""
                query($after: String!) {
                    page: fraudRiskQueueConnection(organizationId: "changing-queue", after: $after) {
                        nodes { id reviewStatus adverseActionApplied } pageInfo { hasNextPage }
                    }
                    status: fraudRiskStatus(organizationId: "changing-queue") { adverseActionMode manualReviewRequired }
                }
                """).variable("after", cursor).execute();
        next.path("page.nodes[*].id").entityList(String.class).containsExactly("queued-b", "queued-later");
        next.path("page.nodes[*].reviewStatus").entityList(String.class).containsExactly("QUEUED", "QUEUED");
        next.path("page.nodes[*].adverseActionApplied").entityList(Boolean.class).containsExactly(false, false);
        next.path("page.pageInfo.hasNextPage").entity(Boolean.class).isEqualTo(false);
        next.path("status.adverseActionMode").entity(String.class).isEqualTo("DISABLED");
        next.path("status.manualReviewRequired").entity(Boolean.class).isEqualTo(true);
    }

    @Test
    void cursorPreservesOriginalBoundaryWhenNewerTicketsArriveOrTheAnchorChanges(@Autowired JdbcTemplate jdbc) {
        String insert = """
                INSERT INTO operational_tickets(id,organization_id,reference_code,source,severity,status,subject,
                        owner_subject_id,idempotency_key,created_at,updated_at)
                VALUES (?, 'moving-tickets', ?, 'OPERATOR_REPORT','LOW','OPEN','Fixture','owner',?,
                        '2026-01-01', CAST(? AS timestamptz))
                """;
        jdbc.update(insert, "moving-a", "a", "a", "2026-01-01T00:00:01.000002Z");
        jdbc.update(insert, "moving-b", "b", "b", "2026-01-01T00:00:01.000001Z");
        jdbc.update(insert, "moving-c", "c", "c", "2026-01-01T00:00:01.000001Z");
        var first = graphQlTester.document(pageQuery(TICKETS)).variable("org", "moving-tickets").variable("count", 1).execute();
        first.path("page.nodes[*].id").entityList(String.class).containsExactly("moving-a");
        String cursor = first.path("page.pageInfo.endCursor").entity(String.class).get();
        jdbc.update("UPDATE operational_tickets SET updated_at = '2026-02-01' WHERE id IN ('moving-a','moving-c')");
        jdbc.update(insert, "moving-new", "new", "new", "2026-03-01T00:00:00Z");
        var next = graphQlTester.document(pageQuery(TICKETS)).variable("org", "moving-tickets").variable("after", cursor).execute();
        next.path("page.nodes[*].id").entityList(String.class).containsExactly("moving-b");
        next.path("page.pageInfo.hasNextPage").entity(Boolean.class).isEqualTo(false);
    }

    private static List<String> expectedIds(String prefix, int count) {
        return IntStream.rangeClosed(1, count)
                .mapToObj(i -> prefix + String.format(Locale.ROOT, "%02d", i))
                .toList();
    }
}
