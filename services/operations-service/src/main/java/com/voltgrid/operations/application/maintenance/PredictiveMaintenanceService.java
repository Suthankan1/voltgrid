package com.voltgrid.operations.application.maintenance;

import com.voltgrid.operations.domain.maintenance.AnomalyAlertMode;
import com.voltgrid.operations.domain.maintenance.AnomalyReviewStatus;
import com.voltgrid.operations.domain.maintenance.AnomalySeverity;
import com.voltgrid.operations.domain.maintenance.AutomatedShutdownMode;
import com.voltgrid.operations.domain.maintenance.MaintenanceAnomalyAlert;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * OPS-06 predictive/anomaly maintenance foundation.
 * Shadow-mode rule alerts only; {@link AutomatedShutdownMode#DISABLED}.
 */
@Service
public class PredictiveMaintenanceService {

    public static final AutomatedShutdownMode AUTOMATED_SHUTDOWN_MODE = AutomatedShutdownMode.DISABLED;
    public static final int MIN_SAMPLES_FOR_ALERT = 3;
    public static final String RULE_STALE_TELEMETRY = "STALE_TELEMETRY_BURST";
    public static final String RULE_FAULT_CODE_REPEAT = "FAULT_CODE_REPEAT";

    private final AnomalyAlertStore store;
    private final Clock clock;

    public PredictiveMaintenanceService(AnomalyAlertStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public AutomatedShutdownMode automatedShutdownMode() {
        return AUTOMATED_SHUTDOWN_MODE;
    }

    public Optional<MaintenanceAnomalyAlert> evaluateStaleTelemetry(
            String organizationId,
            String stationId,
            Integer evseId,
            int consecutiveStaleSamples
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(stationId, "stationId");
        if (consecutiveStaleSamples < MIN_SAMPLES_FOR_ALERT) {
            return Optional.empty();
        }
        Instant now = clock.instant();
        return Optional.of(store.save(new MaintenanceAnomalyAlert(
                "maa_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                stationId.trim(),
                evseId,
                RULE_STALE_TELEMETRY,
                consecutiveStaleSamples >= 10 ? AnomalySeverity.HIGH : AnomalySeverity.MEDIUM,
                "consecutiveStaleSamples=" + consecutiveStaleSamples + "; shadow only; human review required",
                consecutiveStaleSamples,
                AnomalyAlertMode.SHADOW,
                AnomalyReviewStatus.PENDING,
                now,
                null
        )));
    }

    public Optional<MaintenanceAnomalyAlert> evaluateRepeatedFault(
            String organizationId,
            String stationId,
            Integer evseId,
            String faultCode,
            int occurrences
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(stationId, "stationId");
        requireNonBlank(faultCode, "faultCode");
        if (occurrences < MIN_SAMPLES_FOR_ALERT) {
            return Optional.empty();
        }
        Instant now = clock.instant();
        return Optional.of(store.save(new MaintenanceAnomalyAlert(
                "maa_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                stationId.trim(),
                evseId,
                RULE_FAULT_CODE_REPEAT,
                AnomalySeverity.HIGH,
                "faultCode=" + faultCode.trim() + "; occurrences=" + occurrences
                        + "; explainable rule; no automated action",
                occurrences,
                AnomalyAlertMode.SHADOW,
                AnomalyReviewStatus.PENDING,
                now,
                null
        )));
    }

    public MaintenanceAnomalyAlert review(String alertId, AnomalyReviewStatus status) {
        Objects.requireNonNull(status, "status");
        if (status == AnomalyReviewStatus.PENDING) {
            throw new IllegalArgumentException("review status must change from PENDING");
        }
        MaintenanceAnomalyAlert current = store.findById(alertId)
                .orElseThrow(() -> new IllegalArgumentException("Alert not found"));
        Instant now = clock.instant();
        return store.save(new MaintenanceAnomalyAlert(
                current.id(), current.organizationId(), current.stationId(), current.evseId(),
                current.ruleCode(), current.severity(), current.evidence(), current.sampleSize(),
                current.mode(), status, current.createdAt(), now
        ));
    }

    public void automateShutdown(String alertId) {
        if (AUTOMATED_SHUTDOWN_MODE == AutomatedShutdownMode.DISABLED) {
            throw new IllegalStateException(
                    "Automated shutdown is DISABLED; shadow alerts require human validation"
            );
        }
        throw new UnsupportedOperationException("automated shutdown not implemented");
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
