package com.voltgrid.station.application.session;

import com.voltgrid.station.domain.TransactionMeterSample;
import com.voltgrid.station.domain.session.DeliveredEnergyResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Computes session delivered energy from normalized meter samples (DRV-05 / VG-208).
 * Never treats a cumulative register reading as session energy; uses positive deltas only.
 */
@Component
public class DeliveredEnergyCalculator {

    private static final MathContext MATH = new MathContext(12, RoundingMode.HALF_UP);
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);

    public static final String REGISTER = "Energy.Active.Import.Register";
    public static final String INTERVAL = "Energy.Active.Import.Interval";

    public DeliveredEnergyResult calculate(List<TransactionMeterSample> samples) {
        Objects.requireNonNull(samples, "samples");
        List<ScaledPoint> registerPoints = new ArrayList<>();
        List<ScaledPoint> intervalPoints = new ArrayList<>();

        for (TransactionMeterSample sample : samples) {
            if (sample == null || sample.value() == null || sample.sampledAt() == null) {
                continue;
            }
            String measurand = normalize(sample.measurand());
            if (REGISTER.equalsIgnoreCase(measurand)) {
                BigDecimal kwh = toKwh(sample);
                if (kwh != null) {
                    registerPoints.add(new ScaledPoint(sample.sampledAt(), sample.sequenceNumber(), kwh, fingerprint(sample)));
                }
            } else if (INTERVAL.equalsIgnoreCase(measurand)) {
                BigDecimal kwh = toKwh(sample);
                if (kwh != null) {
                    intervalPoints.add(new ScaledPoint(sample.sampledAt(), sample.sequenceNumber(), kwh, fingerprint(sample)));
                }
            }
        }

        if (!intervalPoints.isEmpty()) {
            return sumIntervals(dedupeAndSort(intervalPoints));
        }
        if (!registerPoints.isEmpty()) {
            return sumRegisterDeltas(dedupeAndSort(registerPoints));
        }
        return DeliveredEnergyResult.unknown("no compatible Energy.Active.Import samples");
    }

    private DeliveredEnergyResult sumIntervals(List<ScaledPoint> points) {
        BigDecimal total = BigDecimal.ZERO;
        int accepted = 0;
        for (ScaledPoint point : points) {
            if (point.kwh().signum() < 0) {
                return DeliveredEnergyResult.uncertain("negative interval energy rejected");
            }
            total = total.add(point.kwh(), MATH);
            accepted++;
        }
        if (accepted == 0) {
            return DeliveredEnergyResult.unknown("no usable interval samples");
        }
        return DeliveredEnergyResult.known(total.stripTrailingZeros(), "summed interval samples=" + accepted);
    }

    private DeliveredEnergyResult sumRegisterDeltas(List<ScaledPoint> points) {
        if (points.size() < 2) {
            return DeliveredEnergyResult.uncertain(
                    "register samples present but insufficient for delta (need >= 2)"
            );
        }
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal previous = points.getFirst().kwh();
        int deltas = 0;
        for (int i = 1; i < points.size(); i++) {
            BigDecimal current = points.get(i).kwh();
            int cmp = current.compareTo(previous);
            if (cmp < 0) {
                // Meter reset / rollover: start a new baseline; do not invent negative energy.
                previous = current;
                continue;
            }
            if (cmp == 0) {
                continue; // duplicate / no progress
            }
            total = total.add(current.subtract(previous, MATH), MATH);
            previous = current;
            deltas++;
        }
        if (deltas == 0) {
            return DeliveredEnergyResult.uncertain("register samples produced no positive deltas");
        }
        return DeliveredEnergyResult.known(total.stripTrailingZeros(), "register deltas=" + deltas);
    }

    private static List<ScaledPoint> dedupeAndSort(List<ScaledPoint> points) {
        points.sort(Comparator
                .comparing(ScaledPoint::sampledAt)
                .thenComparingInt(ScaledPoint::sequenceNumber));
        List<ScaledPoint> unique = new ArrayList<>();
        String lastFp = null;
        for (ScaledPoint point : points) {
            if (point.fingerprint().equals(lastFp)) {
                continue;
            }
            unique.add(point);
            lastFp = point.fingerprint();
        }
        return unique;
    }

    /**
     * Applies OCPP unitOfMeasure.multiplier as power-of-ten, then normalizes to kWh when unit is Wh.
     */
    static BigDecimal toKwh(TransactionMeterSample sample) {
        BigDecimal scaled = sample.value().scaleByPowerOfTen(sample.unitMultiplier());
        String unit = sample.unit() == null ? "" : sample.unit().trim().toLowerCase(Locale.ROOT);
        if (unit.isEmpty() || "wh".equals(unit) || "watt-hour".equals(unit) || "watthour".equals(unit)) {
            return scaled.divide(THOUSAND, MATH);
        }
        if ("kwh".equals(unit) || "kilowatt-hour".equals(unit) || "kilowatthour".equals(unit)) {
            return scaled;
        }
        return null; // incompatible / unknown unit — do not invent
    }

    private static String normalize(String measurand) {
        return measurand == null ? "" : measurand.trim();
    }

    private static String fingerprint(TransactionMeterSample sample) {
        return sample.sampledAt() + "|" + sample.sequenceNumber() + "|" + sample.value()
                + "|" + sample.unitMultiplier() + "|" + sample.unit();
    }

    private record ScaledPoint(java.time.Instant sampledAt, int sequenceNumber, BigDecimal kwh, String fingerprint) {
    }
}
