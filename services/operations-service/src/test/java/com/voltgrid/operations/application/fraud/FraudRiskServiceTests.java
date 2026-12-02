package com.voltgrid.operations.application.fraud;

import com.voltgrid.operations.domain.fraud.AdverseActionMode;
import com.voltgrid.operations.domain.fraud.FraudReviewDecision;
import com.voltgrid.operations.domain.fraud.FraudReviewStatus;
import com.voltgrid.operations.domain.fraud.FraudSignalType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FraudRiskServiceTests {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T07:00:00Z"), ZoneOffset.UTC);

    private FraudRiskService fraud;

    @BeforeEach
    void setUp() {
        fraud = new FraudRiskService(new InMemoryFraudRiskStore(), CLOCK);
    }

    @Test
    void adverseActionsStayDisabledAndIdempotentRetriesAreNotFlagged() {
        assertThat(fraud.adverseActionMode()).isEqualTo(AdverseActionMode.DISABLED);

        assertThat(fraud.evaluate(new FraudEvaluationRequest(
                "org-a", FraudSignalType.DUPLICATE_START, "SESSION", "sess-1",
                "op-retry-1", true, Map.of("stationId", "ST-1")
        ))).isEmpty();

        var flagged = fraud.evaluate(new FraudEvaluationRequest(
                "org-a", FraudSignalType.DUPLICATE_START, "SESSION", "sess-2",
                "op-dup-1", false, Map.of("stationId", "ST-1", "token", "secret-token")
        ));
        assertThat(flagged).isPresent();
        assertThat(flagged.get().reviewStatus()).isEqualTo(FraudReviewStatus.QUEUED);
        assertThat(flagged.get().evidenceRedacted()).contains("[REDACTED]");
        assertThat(flagged.get().evidenceRedacted()).doesNotContain("secret-token");
    }

    @Test
    void crossTenantReviewDeniedAndManualDecisionRequired() {
        var flag = fraud.evaluate(new FraudEvaluationRequest(
                "org-a", FraudSignalType.SUSPICIOUS_TOKEN, "TOKEN", "tok-1",
                "op-tok-1", false, Map.of("reason", "shared-device")
        )).orElseThrow();

        assertThatThrownBy(() -> fraud.review(
                "org-b", flag.id(), "reviewer-b", FraudReviewDecision.CONFIRMED, "nope"
        )).isInstanceOf(IllegalArgumentException.class);

        var cleared = fraud.review(
                "org-a", flag.id(), "reviewer-a", FraudReviewDecision.CLEARED, "legitimate retry pattern"
        );
        assertThat(cleared.reviewStatus()).isEqualTo(FraudReviewStatus.CLEARED);
        assertThat(cleared.reviewerUserId()).isEqualTo("reviewer-a");
        assertThat(fraud.queue("org-a", 10)).isEmpty();
    }

    @Test
    void connectionFetchIsBoundedIncludingItsLookahead() {
        assertThat(fraud.queuePage("org-a", null, FraudRiskService.QUEUE_PAGE_MAX + 1)).isEmpty();
        for (int size : new int[] {0, FraudRiskService.QUEUE_PAGE_MAX + 2}) {
            assertThatThrownBy(() -> fraud.queuePage("org-a", null, size)).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void ruleVersioningKeepsExplainableFlags() {
        var v1 = fraud.upsertRule("org-a", "duplicate_start", FraudSignalType.DUPLICATE_START, "v1 {subjectId}");
        var v2 = fraud.upsertRule("org-a", "duplicate_start", FraudSignalType.DUPLICATE_START, "v2 {subjectId}");
        assertThat(v2.version()).isEqualTo(v1.version() + 1);
        assertThat(v2.active()).isTrue();

        var flag = fraud.evaluate(new FraudEvaluationRequest(
                "org-a", FraudSignalType.DUPLICATE_START, "SESSION", "sess-9",
                "op-v2", false, Map.of()
        )).orElseThrow();
        assertThat(flag.ruleId()).isEqualTo(v2.id());
        assertThat(flag.explanation()).contains("v2");
    }
}
