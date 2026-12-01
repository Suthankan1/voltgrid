package com.voltgrid.station.application.session;

import com.voltgrid.station.domain.TransactionMeterSample;
import com.voltgrid.station.domain.session.DeliveredEnergyStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DeliveredEnergyCalculatorTests {

    private final DeliveredEnergyCalculator calculator = new DeliveredEnergyCalculator();

    @Test
    void unknownWhenNoCompatibleSamples() {
        var result = calculator.calculate(List.of(
                sample(1, "2026-12-01T05:00:00Z", "10", "Power.Active.Import", "W", 0)
        ));
        assertThat(result.status()).isEqualTo(DeliveredEnergyStatus.UNKNOWN);
        assertThat(result.deliveredEnergyKwh()).isNull();
    }

    @Test
    void registerIsNotSessionEnergy_usesPositiveDeltasOnly() {
        var result = calculator.calculate(List.of(
                sample(1, "2026-12-01T05:00:00Z", "10000", DeliveredEnergyCalculator.REGISTER, "Wh", 0),
                sample(2, "2026-12-01T05:01:00Z", "11500", DeliveredEnergyCalculator.REGISTER, "Wh", 0),
                sample(3, "2026-12-01T05:02:00Z", "13000", DeliveredEnergyCalculator.REGISTER, "Wh", 0)
        ));
        assertThat(result.status()).isEqualTo(DeliveredEnergyStatus.KNOWN);
        assertThat(result.deliveredEnergyKwh()).isEqualByComparingTo("3.0");
    }

    @Test
    void appliesUnitMultiplierBeforeKwhNormalization() {
        // 12.5 with multiplier 3 => 12500 Wh => 12.5 kWh absolute; delta from 10.0*10^3=10000 Wh
        var result = calculator.calculate(List.of(
                sample(1, "2026-12-01T05:00:00Z", "10.0", DeliveredEnergyCalculator.REGISTER, "Wh", 3),
                sample(2, "2026-12-01T05:01:00Z", "12.5", DeliveredEnergyCalculator.REGISTER, "Wh", 3)
        ));
        assertThat(result.status()).isEqualTo(DeliveredEnergyStatus.KNOWN);
        assertThat(result.deliveredEnergyKwh()).isEqualByComparingTo("2.5");
    }

    @Test
    void ignoresDuplicateFingerprintsAndLateReorderedSamples() {
        var result = calculator.calculate(List.of(
                sample(2, "2026-12-01T05:01:00Z", "12", DeliveredEnergyCalculator.REGISTER, "kWh", 0),
                sample(1, "2026-12-01T05:00:00Z", "10", DeliveredEnergyCalculator.REGISTER, "kWh", 0),
                sample(2, "2026-12-01T05:01:00Z", "12", DeliveredEnergyCalculator.REGISTER, "kWh", 0)
        ));
        assertThat(result.status()).isEqualTo(DeliveredEnergyStatus.KNOWN);
        assertThat(result.deliveredEnergyKwh()).isEqualByComparingTo("2");
    }

    @Test
    void meterResetDoesNotCreateNegativeEnergy() {
        var result = calculator.calculate(List.of(
                sample(1, "2026-12-01T05:00:00Z", "50", DeliveredEnergyCalculator.REGISTER, "kWh", 0),
                sample(2, "2026-12-01T05:01:00Z", "52", DeliveredEnergyCalculator.REGISTER, "kWh", 0),
                sample(3, "2026-12-01T05:02:00Z", "1", DeliveredEnergyCalculator.REGISTER, "kWh", 0),
                sample(4, "2026-12-01T05:03:00Z", "3", DeliveredEnergyCalculator.REGISTER, "kWh", 0)
        ));
        assertThat(result.status()).isEqualTo(DeliveredEnergyStatus.KNOWN);
        assertThat(result.deliveredEnergyKwh()).isEqualByComparingTo("4"); // 2 + 2 after reset
    }

    @Test
    void singleRegisterSampleIsUncertainNotFabricatedZero() {
        var result = calculator.calculate(List.of(
                sample(1, "2026-12-01T05:00:00Z", "10000", DeliveredEnergyCalculator.REGISTER, "Wh", 0)
        ));
        assertThat(result.status()).isEqualTo(DeliveredEnergyStatus.UNCERTAIN);
        assertThat(result.deliveredEnergyKwh()).isNull();
    }

    @Test
    void prefersIntervalSumWhenPresent() {
        var result = calculator.calculate(List.of(
                sample(1, "2026-12-01T05:00:00Z", "1000", DeliveredEnergyCalculator.INTERVAL, "Wh", 0),
                sample(2, "2026-12-01T05:01:00Z", "500", DeliveredEnergyCalculator.INTERVAL, "Wh", 0),
                sample(3, "2026-12-01T05:00:00Z", "99999", DeliveredEnergyCalculator.REGISTER, "Wh", 0)
        ));
        assertThat(result.status()).isEqualTo(DeliveredEnergyStatus.KNOWN);
        assertThat(result.deliveredEnergyKwh()).isEqualByComparingTo("1.5");
    }

    private static TransactionMeterSample sample(
            int seq,
            String at,
            String value,
            String measurand,
            String unit,
            int multiplier
    ) {
        return new TransactionMeterSample(
                "STATION-1",
                "txn-1",
                seq,
                Instant.parse(at),
                new BigDecimal(value),
                measurand,
                "Sample.Periodic",
                null,
                "Outlet",
                unit,
                multiplier
        );
    }
}
