package com.voltgrid.station.application.freshness;

import com.voltgrid.station.domain.ConnectorStatus;
import com.voltgrid.station.domain.freshness.StatusFreshness;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Evaluates connector occupancy freshness from authoritative observed-at timestamps.
 * Does not invent observations; missing or implausibly future times are UNKNOWN.
 */
@Component
public class ConnectorStatusFreshnessEvaluator {

    private final Duration staleAfter;
    private final Duration maxFutureSkew;

    public ConnectorStatusFreshnessEvaluator(
            @Value("${voltgrid.station.stale-after-seconds:600}") long staleAfterSeconds,
            @Value("${voltgrid.station.connector-status-max-future-skew-seconds:120}") long maxFutureSkewSeconds
    ) {
        this.staleAfter = Duration.ofSeconds(staleAfterSeconds);
        this.maxFutureSkew = Duration.ofSeconds(maxFutureSkewSeconds);
    }

    public StatusFreshness evaluate(Instant statusObservedAt, Instant now) {
        if (statusObservedAt == null || now == null) {
            return StatusFreshness.UNKNOWN;
        }
        if (statusObservedAt.isAfter(now.plus(maxFutureSkew))) {
            return StatusFreshness.UNKNOWN;
        }
        Instant effectiveObserved = statusObservedAt.isAfter(now) ? now : statusObservedAt;
        // Align with StationLivenessService: age >= staleAfter is stale (!isAfter(cutoff)).
        if (!effectiveObserved.isAfter(now.minus(staleAfter))) {
            return StatusFreshness.STALE;
        }
        return StatusFreshness.FRESH;
    }

    /**
     * Definitive availability requires both AVAILABLE and FRESH.
     * Offline station connectivity is a separate signal; this only covers connector occupancy trust.
     */
    public boolean isDefinitivelyAvailable(ConnectorStatus status, StatusFreshness freshness) {
        return status == ConnectorStatus.AVAILABLE && freshness == StatusFreshness.FRESH;
    }

    public Duration staleAfter() {
        return staleAfter;
    }
}
