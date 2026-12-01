package com.voltgrid.operations.application.fraud;

import com.voltgrid.operations.PostgresTestConfiguration;
import com.voltgrid.operations.domain.fraud.AdverseActionMode;
import com.voltgrid.operations.domain.fraud.FraudReviewDecision;
import com.voltgrid.operations.domain.fraud.FraudReviewStatus;
import com.voltgrid.operations.domain.fraud.FraudSignalType;
import com.voltgrid.operations.infrastructure.persistence.fraud.FraudRiskFlagJpaRepository;
import com.voltgrid.operations.infrastructure.persistence.fraud.FraudRiskRuleJpaRepository;
import com.voltgrid.operations.infrastructure.persistence.fraud.JpaFraudRiskStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "voltgrid.security.require-auth=false"
        }
)
@Import(PostgresTestConfiguration.class)
class JpaFraudRiskStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T13:30:00Z");

    @Autowired
    private JpaFraudRiskStore store;

    @Autowired
    private FraudRiskRuleJpaRepository ruleRepository;

    @Autowired
    private FraudRiskFlagJpaRepository flagRepository;

    @BeforeEach
    void clean() {
        flagRepository.deleteAll();
        ruleRepository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaFraudRiskStore.class);
        assertThat(store).isNotInstanceOf(InMemoryFraudRiskStore.class);
    }

    @Test
    void evaluateAndReviewSurviveReloadWithAdverseActionsDisabled() {
        FraudRiskService service = new FraudRiskService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.adverseActionMode()).isEqualTo(AdverseActionMode.DISABLED);

        var rule = service.upsertRule(
                "org-fraud",
                "duplicate_start",
                FraudSignalType.DUPLICATE_START,
                "flag {subjectId}"
        );
        assertThat(rule.active()).isTrue();

        var flag = service.evaluate(new FraudEvaluationRequest(
                "org-fraud",
                FraudSignalType.DUPLICATE_START,
                "SESSION",
                "sess-jpa-1",
                "op-jpa-1",
                false,
                Map.of("stationId", "ST-9", "token", "secret")
        )).orElseThrow();
        assertThat(flag.reviewStatus()).isEqualTo(FraudReviewStatus.QUEUED);
        assertThat(flag.evidenceRedacted()).contains("[REDACTED]");
        assertThat(flag.evidenceRedacted()).doesNotContain("secret");

        var reloaded = store.findFlagById(flag.id()).orElseThrow();
        assertThat(reloaded.operationRef()).isEqualTo("op-jpa-1");
        assertThat(reloaded.ruleId()).isEqualTo(rule.id());
        assertThat(store.listQueued("org-fraud", 10)).hasSize(1);

        var cleared = service.review(
                "org-fraud",
                flag.id(),
                "reviewer-1",
                FraudReviewDecision.CLEARED,
                "legitimate"
        );
        assertThat(cleared.reviewStatus()).isEqualTo(FraudReviewStatus.CLEARED);
        assertThat(store.findFlagById(flag.id()).orElseThrow().reviewerUserId()).isEqualTo("reviewer-1");
        assertThat(store.listQueued("org-fraud", 10)).isEmpty();
    }
}
