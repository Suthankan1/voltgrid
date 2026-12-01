package com.voltgrid.station.domain.session;

import com.voltgrid.station.domain.TransactionStatus;
import com.voltgrid.station.domain.freshness.StatusFreshness;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Driver-facing live session projection. Does not claim payment success or fabricate zeros.
 */
public record LiveSessionSnapshot(
        String stationId,
        String transactionId,
        int evseId,
        TransactionStatus lifecycleStatus,
        Instant startedAt,
        Instant endedAt,
        Duration elapsed,
        DeliveredEnergyStatus deliveredEnergyStatus,
        BigDecimal deliveredEnergyKwh,
        BigDecimal latestPowerKw,
        BigDecimal socPercent,
        Instant lastSampledAt,
        StatusFreshness measurementFreshness,
        EstimateStatus estimateStatus,
        BigDecimal estimatedCostLkr,
        LiveSessionTransportMode transportMode,
        LiveSessionPaymentDisplayMode paymentDisplayMode,
        List<String> unknownFields,
        String detail
) {
}
