package com.voltgrid.operations.application.maintenance;

import com.voltgrid.operations.domain.maintenance.AnomalyAlertMode;
import com.voltgrid.operations.domain.maintenance.AnomalyReviewStatus;
import com.voltgrid.operations.domain.maintenance.AutomatedShutdownMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PredictiveMaintenanceServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private PredictiveMaintenanceService service;

    @BeforeEach
    void setUp() {
        service = new PredictiveMaintenanceService(new InMemoryAnomalyAlertStore(), CLOCK);
    }

    @Test
    void automatedShutdownDisabledAndShadowAlertsNeedReview() {
        assertThat(service.automatedShutdownMode()).isEqualTo(AutomatedShutdownMode.DISABLED);
        assertThat(service.evaluateStaleTelemetry("org-a", "ST-1", 1, 2)).isEmpty();

        var alert = service.evaluateStaleTelemetry("org-a", "ST-1", 1, 5).orElseThrow();
        assertThat(alert.mode()).isEqualTo(AnomalyAlertMode.SHADOW);
        assertThat(alert.reviewStatus()).isEqualTo(AnomalyReviewStatus.PENDING);
        assertThat(alert.evidence()).contains("human review");

        var reviewed = service.review(alert.id(), AnomalyReviewStatus.REJECTED_FP);
        assertThat(reviewed.reviewStatus()).isEqualTo(AnomalyReviewStatus.REJECTED_FP);

        assertThatThrownBy(() -> service.automateShutdown(alert.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }

    @Test
    void repeatedFaultCreatesHighSeverityShadowAlert() {
        var alert = service.evaluateRepeatedFault("org-a", "ST-2", null, "ConnectorLockFailure", 4)
                .orElseThrow();
        assertThat(alert.ruleCode()).isEqualTo(PredictiveMaintenanceService.RULE_FAULT_CODE_REPEAT);
        assertThat(alert.severity().name()).isEqualTo("HIGH");
    }
}
