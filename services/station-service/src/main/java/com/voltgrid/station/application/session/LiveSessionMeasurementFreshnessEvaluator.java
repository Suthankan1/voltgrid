package com.voltgrid.station.application.session;

import com.voltgrid.station.domain.freshness.StatusFreshness;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Freshness of live session measurements from last sampled-at (DRV-05 / CORE-04 aligned).
 */
@Component
public class LiveSessionMeasurementFreshnessEvaluator {

    private final Duration staleAfter;
    private final Duration maxFutureSkew;

    public LiveSessionMeasurementFreshnessEvaluator(
            @Value("${voltgrid.station.live-session-stale-after-seconds:120}") long staleAfterSeconds,
            @Value("${voltgrid.station.live-session-max-future-skew-seconds:120}") long maxFutureSkewSeconds
    ) {
        this.staleAfter = Duration.ofSeconds(staleAfterSeconds);
        this.maxFutureSkew = Duration.ofSeconds(maxFutureSkewSeconds);
    }

    public StatusFreshness evaluate(Instant lastSampledAt, Instant now) {
        if (lastSampledAt == null || now == null) {
            return StatusFreshness.UNKNOWN;
        }
        if (lastSampledAt.isAfter(now.plus(maxFutureSkew))) {
            return StatusFreshness.UNKNOWN;
        }
        Instant effective = lastSampledAt.isAfter(now) ? now : lastSampledAt;
        if (!effective.isAfter(now.minus(staleAfter))) {
            return StatusFreshness.STALE;
        }
        return StatusFreshness.FRESH;
    }

    public Duration staleAfter() {
        return staleAfter;
    }
}
