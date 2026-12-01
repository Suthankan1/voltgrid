package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.session.LiveSessionSnapshot;

import java.math.BigDecimal;
import java.util.List;

public record LiveSessionView(
        String stationId,
        String transactionId,
        int evseId,
        String lifecycleStatus,
        String startedAt,
        String endedAt,
        Long elapsedSeconds,
        String deliveredEnergyStatus,
        BigDecimal deliveredEnergyKwh,
        BigDecimal latestPowerKw,
        BigDecimal socPercent,
        String lastSampledAt,
        String measurementFreshness,
        String estimateStatus,
        BigDecimal estimatedCostLkr,
        String transportMode,
        String paymentDisplayMode,
        List<String> unknownFields,
        String detail
) {
    public static LiveSessionView from(LiveSessionSnapshot snapshot) {
        return new LiveSessionView(
                snapshot.stationId(),
                snapshot.transactionId(),
                snapshot.evseId(),
                snapshot.lifecycleStatus() == null ? "UNKNOWN" : snapshot.lifecycleStatus().name(),
                snapshot.startedAt() == null ? null : snapshot.startedAt().toString(),
                snapshot.endedAt() == null ? null : snapshot.endedAt().toString(),
                snapshot.elapsed() == null ? null : snapshot.elapsed().getSeconds(),
                snapshot.deliveredEnergyStatus().name(),
                snapshot.deliveredEnergyKwh(),
                snapshot.latestPowerKw(),
                snapshot.socPercent(),
                snapshot.lastSampledAt() == null ? null : snapshot.lastSampledAt().toString(),
                snapshot.measurementFreshness().name(),
                snapshot.estimateStatus().name(),
                snapshot.estimatedCostLkr(),
                snapshot.transportMode().name(),
                snapshot.paymentDisplayMode().name(),
                snapshot.unknownFields(),
                snapshot.detail()
        );
    }
}
