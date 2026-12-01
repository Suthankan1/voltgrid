package com.voltgrid.station.application.session;

import com.voltgrid.station.domain.ChargingTransaction;
import com.voltgrid.station.domain.TransactionMeterSample;
import com.voltgrid.station.domain.TransactionStatus;
import com.voltgrid.station.domain.freshness.StatusFreshness;
import com.voltgrid.station.domain.session.DeliveredEnergyResult;
import com.voltgrid.station.domain.session.DeliveredEnergyStatus;
import com.voltgrid.station.domain.session.EstimateStatus;
import com.voltgrid.station.domain.session.LiveSessionPaymentDisplayMode;
import com.voltgrid.station.domain.session.LiveSessionSnapshot;
import com.voltgrid.station.domain.session.LiveSessionTransportMode;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * DRV-05 live session projection foundation.
 * Ownership subject is required; payment display and streaming stay disabled.
 * Does not dispatch live hardware or invent meter values.
 */
@Service
public class DriverLiveSessionProjectionService {

    public static final LiveSessionTransportMode TRANSPORT_MODE = LiveSessionTransportMode.POLL_ONLY;
    public static final LiveSessionPaymentDisplayMode PAYMENT_DISPLAY_MODE =
            LiveSessionPaymentDisplayMode.DISABLED;
    public static final int MAX_SAMPLES = 500;

    private static final MathContext MATH = new MathContext(12, RoundingMode.HALF_UP);
    private static final String POWER_IMPORT = "Power.Active.Import";
    private static final String SOC = "SoC";

    private final DeliveredEnergyCalculator energyCalculator;
    private final LiveSessionMeasurementFreshnessEvaluator freshnessEvaluator;

    public DriverLiveSessionProjectionService(
            DeliveredEnergyCalculator energyCalculator,
            LiveSessionMeasurementFreshnessEvaluator freshnessEvaluator
    ) {
        this.energyCalculator = energyCalculator;
        this.freshnessEvaluator = freshnessEvaluator;
    }

    public LiveSessionSnapshot project(
            ChargingTransaction transaction,
            List<TransactionMeterSample> samples,
            String driverSubjectId,
            Instant now,
            BigDecimal estimatedCostLkr
    ) {
        Objects.requireNonNull(transaction, "transaction");
        Objects.requireNonNull(now, "now");
        List<TransactionMeterSample> safeSamples = samples == null ? List.of() : samples;

        if (isBlank(driverSubjectId)) {
            return deniedOwnership(transaction, now);
        }
        if (isBlank(transaction.stationId()) || isBlank(transaction.transactionId())) {
            return deniedInvalid(transaction, now, "stationId and transactionId are required");
        }

        List<TransactionMeterSample> bounded = safeSamples.stream()
                .filter(Objects::nonNull)
                .sorted(Comparator
                        .comparing(TransactionMeterSample::sampledAt, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparingInt(TransactionMeterSample::sequenceNumber))
                .limit(MAX_SAMPLES)
                .toList();

        DeliveredEnergyResult energy = energyCalculator.calculate(bounded);
        BigDecimal latestPowerKw = latestPowerKw(bounded);
        BigDecimal socPercent = latestSocPercent(bounded);
        Instant lastSampledAt = bounded.stream()
                .map(TransactionMeterSample::sampledAt)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
        StatusFreshness freshness = freshnessEvaluator.evaluate(lastSampledAt, now);

        Duration elapsed = elapsed(transaction, now);
        List<String> unknownFields = new ArrayList<>();
        if (energy.status() != DeliveredEnergyStatus.KNOWN) {
            unknownFields.add("deliveredEnergyKwh");
        }
        if (latestPowerKw == null) {
            unknownFields.add("latestPowerKw");
        }
        if (socPercent == null) {
            unknownFields.add("socPercent");
        }
        if (lastSampledAt == null) {
            unknownFields.add("lastSampledAt");
        }

        EstimateStatus estimateStatus;
        BigDecimal estimate;
        if (estimatedCostLkr == null) {
            estimateStatus = EstimateStatus.UNAVAILABLE;
            estimate = null;
            unknownFields.add("estimatedCostLkr");
        } else {
            // Estimate is never settlement; payment display remains DISABLED.
            estimateStatus = EstimateStatus.AVAILABLE;
            estimate = estimatedCostLkr;
        }

        return new LiveSessionSnapshot(
                transaction.stationId(),
                transaction.transactionId(),
                transaction.evseId(),
                transaction.status(),
                transaction.startedAt(),
                transaction.endedAt(),
                elapsed,
                energy.status(),
                energy.status() == DeliveredEnergyStatus.KNOWN ? energy.deliveredEnergyKwh() : null,
                latestPowerKw,
                socPercent,
                lastSampledAt,
                freshness,
                estimateStatus,
                estimate,
                TRANSPORT_MODE,
                PAYMENT_DISPLAY_MODE,
                List.copyOf(unknownFields),
                energy.detail()
        );
    }

    private LiveSessionSnapshot deniedOwnership(ChargingTransaction transaction, Instant now) {
        return new LiveSessionSnapshot(
                transaction.stationId(),
                transaction.transactionId(),
                transaction.evseId(),
                transaction.status(),
                transaction.startedAt(),
                transaction.endedAt(),
                elapsed(transaction, now),
                DeliveredEnergyStatus.UNKNOWN,
                null,
                null,
                null,
                null,
                StatusFreshness.UNKNOWN,
                EstimateStatus.DISABLED,
                null,
                TRANSPORT_MODE,
                PAYMENT_DISPLAY_MODE,
                List.of(
                        "deliveredEnergyKwh",
                        "latestPowerKw",
                        "socPercent",
                        "lastSampledAt",
                        "estimatedCostLkr",
                        "ownership"
                ),
                "driver ownership subject is required"
        );
    }

    private LiveSessionSnapshot deniedInvalid(ChargingTransaction transaction, Instant now, String detail) {
        return new LiveSessionSnapshot(
                transaction.stationId(),
                transaction.transactionId(),
                transaction.evseId(),
                transaction.status(),
                transaction.startedAt(),
                transaction.endedAt(),
                elapsed(transaction, now),
                DeliveredEnergyStatus.UNKNOWN,
                null,
                null,
                null,
                null,
                StatusFreshness.UNKNOWN,
                EstimateStatus.DISABLED,
                null,
                TRANSPORT_MODE,
                PAYMENT_DISPLAY_MODE,
                List.of("transaction"),
                detail
        );
    }

    private static Duration elapsed(ChargingTransaction transaction, Instant now) {
        Instant start = transaction.startedAt();
        if (start == null) {
            return null;
        }
        Instant end = transaction.status() == TransactionStatus.ENDED && transaction.endedAt() != null
                ? transaction.endedAt()
                : now;
        if (end.isBefore(start)) {
            return null;
        }
        return Duration.between(start, end);
    }

    private static BigDecimal latestPowerKw(List<TransactionMeterSample> samples) {
        return samples.stream()
                .filter(sample -> POWER_IMPORT.equalsIgnoreCase(normalize(sample.measurand())))
                .filter(sample -> sample.value() != null && sample.sampledAt() != null)
                .max(Comparator
                        .comparing(TransactionMeterSample::sampledAt)
                        .thenComparingInt(TransactionMeterSample::sequenceNumber))
                .map(DriverLiveSessionProjectionService::toKw)
                .orElse(null);
    }

    private static BigDecimal latestSocPercent(List<TransactionMeterSample> samples) {
        return samples.stream()
                .filter(sample -> {
                    String m = normalize(sample.measurand());
                    return SOC.equalsIgnoreCase(m) || "SoC.StateOfCharge".equalsIgnoreCase(m);
                })
                .filter(sample -> sample.value() != null && sample.sampledAt() != null)
                .max(Comparator
                        .comparing(TransactionMeterSample::sampledAt)
                        .thenComparingInt(TransactionMeterSample::sequenceNumber))
                .map(sample -> sample.value().scaleByPowerOfTen(sample.unitMultiplier()))
                .orElse(null);
    }

    private static BigDecimal toKw(TransactionMeterSample sample) {
        BigDecimal scaled = sample.value().scaleByPowerOfTen(sample.unitMultiplier());
        String unit = sample.unit() == null ? "" : sample.unit().trim().toLowerCase(Locale.ROOT);
        if (unit.isEmpty() || "w".equals(unit) || "watt".equals(unit)) {
            return scaled.divide(BigDecimal.valueOf(1000), MATH).stripTrailingZeros();
        }
        if ("kw".equals(unit) || "kilowatt".equals(unit)) {
            return scaled.stripTrailingZeros();
        }
        return null;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
