package com.voltgrid.station.application.freshness;

import com.voltgrid.station.domain.ConnectorStatus;
import com.voltgrid.station.domain.freshness.StatusFreshness;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class ConnectorStatusFreshnessEvaluatorTests {

    private final ConnectorStatusFreshnessEvaluator evaluator =
            new ConnectorStatusFreshnessEvaluator(600, 120);

    private final Instant now = Instant.parse("2026-12-01T04:00:00Z");

    @Test
    void missingObservedAtIsUnknown() {
        assertThat(evaluator.evaluate(null, now)).isEqualTo(StatusFreshness.UNKNOWN);
        assertThat(evaluator.isDefinitivelyAvailable(ConnectorStatus.AVAILABLE, StatusFreshness.UNKNOWN))
                .isFalse();
    }

    @Test
    void freshAvailableIsDefinitivelyAvailable() {
        Instant observed = Instant.parse("2026-12-01T03:55:00Z");
        StatusFreshness freshness = evaluator.evaluate(observed, now);
        assertThat(freshness).isEqualTo(StatusFreshness.FRESH);
        assertThat(evaluator.isDefinitivelyAvailable(ConnectorStatus.AVAILABLE, freshness)).isTrue();
    }

    @Test
    void staleAvailableIsNeverDefinitivelyAvailable() {
        Instant observed = Instant.parse("2026-12-01T03:49:59Z");
        StatusFreshness freshness = evaluator.evaluate(observed, now);
        assertThat(freshness).isEqualTo(StatusFreshness.STALE);
        assertThat(evaluator.isDefinitivelyAvailable(ConnectorStatus.AVAILABLE, freshness)).isFalse();
    }

    @Test
    void thresholdEdgeAtExactlyStaleAfterIsStale() {
        Instant observed = Instant.parse("2026-12-01T03:50:00Z");
        assertThat(evaluator.evaluate(observed, now)).isEqualTo(StatusFreshness.STALE);
    }

    @Test
    void thresholdEdgeJustInsideWindowIsFresh() {
        Instant observed = Instant.parse("2026-12-01T03:50:01Z");
        assertThat(evaluator.evaluate(observed, now)).isEqualTo(StatusFreshness.FRESH);
    }

    @Test
    void futureWithinSkewTreatedAsFresh() {
        Instant observed = Instant.parse("2026-12-01T04:01:00Z");
        assertThat(evaluator.evaluate(observed, now)).isEqualTo(StatusFreshness.FRESH);
    }

    @Test
    void futureBeyondSkewIsUnknown() {
        Instant observed = Instant.parse("2026-12-01T04:03:00Z");
        assertThat(evaluator.evaluate(observed, now)).isEqualTo(StatusFreshness.UNKNOWN);
    }

    @Test
    void occupiedFreshIsNotDefinitivelyAvailable() {
        assertThat(evaluator.isDefinitivelyAvailable(
                ConnectorStatus.OCCUPIED,
                StatusFreshness.FRESH
        )).isFalse();
    }

    @Test
    void faultedIsNotDefinitivelyAvailableEvenWhenFresh() {
        assertThat(evaluator.isDefinitivelyAvailable(
                ConnectorStatus.FAULTED,
                StatusFreshness.FRESH
        )).isFalse();
    }
}
