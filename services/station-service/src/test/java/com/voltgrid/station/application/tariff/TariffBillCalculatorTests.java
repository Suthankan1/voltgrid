package com.voltgrid.station.application.tariff;

import com.voltgrid.station.domain.tariff.BillCalculation;
import com.voltgrid.station.domain.tariff.BillOutcome;
import com.voltgrid.station.domain.tariff.MeterQuality;
import com.voltgrid.station.domain.tariff.RoundingPolicy;
import com.voltgrid.station.domain.tariff.SessionUsage;
import com.voltgrid.station.domain.tariff.TariffComponent;
import com.voltgrid.station.domain.tariff.TariffComponentType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TariffBillCalculatorTests {

    private final TariffBillCalculator calculator = new TariffBillCalculator();
    private static final RoundingPolicy POLICY = RoundingPolicy.HALF_UP_SCALE_2;

    @Test
    void goldenMixedComponents() {
        List<TariffComponent> components = List.of(
                new TariffComponent(TariffComponentType.ENERGY_KWH, bd("85.50"), null),
                new TariffComponent(TariffComponentType.TIME_MINUTE, bd("0.50"), null),
                new TariffComponent(TariffComponentType.SESSION, bd("100.00"), null),
                new TariffComponent(TariffComponentType.IDLE_MINUTE, bd("2.00"), null)
        );
        SessionUsage usage = new SessionUsage(
                bd("12.345"), bd("47"), bd("8"), BigDecimal.ONE, MeterQuality.VALID
        );

        BillCalculation bill = calculator.calculate(components, usage, POLICY);

        // energy 12.345 * 85.50 = 1055.4975 → 1055.50
        // time 47 * 0.50 = 23.50
        // session 100.00
        // idle 8 * 2.00 = 16.00
        assertThat(bill.outcome()).isEqualTo(BillOutcome.CALCULATED);
        assertThat(bill.subtotalLkr()).isEqualByComparingTo("1195.00");
        assertThat(bill.taxTotalLkr()).isEqualByComparingTo("0.00");
        assertThat(bill.totalLkr()).isEqualByComparingTo("1195.00");
    }

    @Test
    void roundsHalfUpAtScaleTwo() {
        List<TariffComponent> components = List.of(
                new TariffComponent(TariffComponentType.ENERGY_KWH, bd("10.005"), null)
        );
        SessionUsage usage = SessionUsage.estimate(bd("1"), bd("0"), bd("0"));

        BillCalculation bill = calculator.calculate(components, usage, POLICY);

        assertThat(bill.totalLkr()).isEqualByComparingTo("10.01");
    }

    @Test
    void appliesSyntheticTaxBpsWithoutInventingCounselApproval() {
        List<TariffComponent> components = List.of(
                new TariffComponent(TariffComponentType.SESSION, bd("100.00"), 1800)
        );
        SessionUsage usage = SessionUsage.estimate(bd("0"), bd("0"), bd("0"));

        BillCalculation bill = calculator.calculate(components, usage, POLICY);

        assertThat(bill.subtotalLkr()).isEqualByComparingTo("100.00");
        assertThat(bill.taxTotalLkr()).isEqualByComparingTo("18.00");
        assertThat(bill.totalLkr()).isEqualByComparingTo("118.00");
    }

    @Test
    void missingMeterRoutesToReviewInsteadOfZeroEnergy() {
        List<TariffComponent> components = List.of(
                new TariffComponent(TariffComponentType.ENERGY_KWH, bd("90.00"), null)
        );
        SessionUsage usage = new SessionUsage(null, bd("10"), bd("0"), BigDecimal.ONE, MeterQuality.MISSING);

        BillCalculation bill = calculator.calculate(components, usage, POLICY);

        assertThat(bill.outcome()).isEqualTo(BillOutcome.NEEDS_REVIEW);
        assertThat(bill.reviewReason()).isEqualTo("MISSING_METER");
        assertThat(bill.totalLkr()).isEqualByComparingTo("0.00");
    }

    @Test
    void negativeAndResetMetersNeedReview() {
        List<TariffComponent> energy = List.of(
                new TariffComponent(TariffComponentType.ENERGY_KWH, bd("90.00"), null)
        );

        assertThat(calculator.calculate(
                energy,
                new SessionUsage(bd("1"), bd("1"), bd("0"), BigDecimal.ONE, MeterQuality.NEGATIVE),
                POLICY
        ).reviewReason()).isEqualTo("NEGATIVE_METER");

        assertThat(calculator.calculate(
                energy,
                new SessionUsage(bd("1"), bd("1"), bd("0"), BigDecimal.ONE, MeterQuality.RESET),
                POLICY
        ).reviewReason()).isEqualTo("METER_RESET");

        assertThat(calculator.calculate(
                energy,
                new SessionUsage(bd("1"), bd("1"), bd("0"), BigDecimal.ONE, MeterQuality.INCOMPLETE),
                POLICY
        ).reviewReason()).isEqualTo("INCOMPLETE_SESSION");
    }

    @Test
    void sessionOnlyFeeStillCalculatesWithoutEnergyMeter() {
        List<TariffComponent> components = List.of(
                new TariffComponent(TariffComponentType.SESSION, bd("250.00"), null)
        );
        SessionUsage usage = new SessionUsage(null, bd("0"), bd("0"), BigDecimal.ONE, MeterQuality.MISSING);

        BillCalculation bill = calculator.calculate(components, usage, POLICY);

        assertThat(bill.outcome()).isEqualTo(BillOutcome.CALCULATED);
        assertThat(bill.totalLkr()).isEqualByComparingTo("250.00");
    }

    @Test
    void historicalSnapshotComponentsIgnoreLaterPriceChanges() {
        List<TariffComponent> quoted = List.of(
                new TariffComponent(TariffComponentType.ENERGY_KWH, bd("80.00"), null)
        );
        List<TariffComponent> laterEdit = List.of(
                new TariffComponent(TariffComponentType.ENERGY_KWH, bd("999.00"), null)
        );
        SessionUsage actual = SessionUsage.estimate(bd("2.5"), bd("0"), bd("0"));

        BillCalculation fromQuote = calculator.calculate(quoted, actual, POLICY);
        BillCalculation fromLive = calculator.calculate(laterEdit, actual, POLICY);

        assertThat(fromQuote.totalLkr()).isEqualByComparingTo("200.00");
        assertThat(fromLive.totalLkr()).isEqualByComparingTo("2497.50");
        assertThat(fromQuote.totalLkr()).isNotEqualByComparingTo(fromLive.totalLkr());
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
