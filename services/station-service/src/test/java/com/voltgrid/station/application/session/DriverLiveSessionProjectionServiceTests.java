package com.voltgrid.station.application.session;

import com.voltgrid.station.domain.ChargingTransaction;
import com.voltgrid.station.domain.TransactionMeterSample;
import com.voltgrid.station.domain.TransactionStatus;
import com.voltgrid.station.domain.freshness.StatusFreshness;
import com.voltgrid.station.domain.session.DeliveredEnergyStatus;
import com.voltgrid.station.domain.session.EstimateStatus;
import com.voltgrid.station.domain.session.LiveSessionPaymentDisplayMode;
import com.voltgrid.station.domain.session.LiveSessionSnapshot;
import com.voltgrid.station.domain.session.LiveSessionTransportMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DriverLiveSessionProjectionServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T05:10:00Z");
    private static final Instant START = Instant.parse("2026-12-01T05:00:00Z");

    private DriverLiveSessionProjectionService service;

    @BeforeEach
    void setUp() {
        service = new DriverLiveSessionProjectionService(
                new DeliveredEnergyCalculator(),
                new LiveSessionMeasurementFreshnessEvaluator(120, 120)
        );
    }

    @Test
    void transportAndPaymentModesStayGated() {
        assertThat(DriverLiveSessionProjectionService.TRANSPORT_MODE)
                .isEqualTo(LiveSessionTransportMode.POLL_ONLY);
        assertThat(DriverLiveSessionProjectionService.PAYMENT_DISPLAY_MODE)
                .isEqualTo(LiveSessionPaymentDisplayMode.DISABLED);
    }

    @Test
    void deniesBlankOwnershipWithoutFabricatingEnergy() {
        LiveSessionSnapshot snapshot = service.project(
                activeTxn(),
                List.of(register(1, "2026-12-01T05:09:00Z", "11000"),
                        register(2, "2026-12-01T05:09:30Z", "12000")),
                " ",
                NOW,
                new BigDecimal("150.00")
        );

        assertThat(snapshot.deliveredEnergyStatus()).isEqualTo(DeliveredEnergyStatus.UNKNOWN);
        assertThat(snapshot.deliveredEnergyKwh()).isNull();
        assertThat(snapshot.estimateStatus()).isEqualTo(EstimateStatus.DISABLED);
        assertThat(snapshot.unknownFields()).contains("ownership");
        assertThat(snapshot.paymentDisplayMode()).isEqualTo(LiveSessionPaymentDisplayMode.DISABLED);
    }

    @Test
    void projectsDeliveredEnergyPowerSocAndFreshElapsed() {
        LiveSessionSnapshot snapshot = service.project(
                activeTxn(),
                List.of(
                        register(1, "2026-12-01T05:00:00Z", "10000"),
                        register(2, "2026-12-01T05:09:00Z", "13000"),
                        power(3, "2026-12-01T05:09:30Z", "7200"),
                        soc(4, "2026-12-01T05:09:45Z", "61")
                ),
                "driver-1",
                NOW,
                new BigDecimal("275.50")
        );

        assertThat(snapshot.deliveredEnergyStatus()).isEqualTo(DeliveredEnergyStatus.KNOWN);
        assertThat(snapshot.deliveredEnergyKwh()).isEqualByComparingTo("3.0");
        assertThat(snapshot.latestPowerKw()).isEqualByComparingTo("7.2");
        assertThat(snapshot.socPercent()).isEqualByComparingTo("61");
        assertThat(snapshot.measurementFreshness()).isEqualTo(StatusFreshness.FRESH);
        assertThat(snapshot.elapsed()).isEqualTo(Duration.ofMinutes(10));
        assertThat(snapshot.estimateStatus()).isEqualTo(EstimateStatus.AVAILABLE);
        assertThat(snapshot.estimatedCostLkr()).isEqualByComparingTo("275.50");
        assertThat(snapshot.transportMode()).isEqualTo(LiveSessionTransportMode.POLL_ONLY);
        assertThat(snapshot.paymentDisplayMode()).isEqualTo(LiveSessionPaymentDisplayMode.DISABLED);
        assertThat(snapshot.unknownFields()).isEmpty();
    }

    @Test
    void missingMeterYieldsUnknownEnergyNotZero() {
        LiveSessionSnapshot snapshot = service.project(
                activeTxn(),
                List.of(),
                "driver-1",
                NOW,
                null
        );

        assertThat(snapshot.deliveredEnergyStatus()).isEqualTo(DeliveredEnergyStatus.UNKNOWN);
        assertThat(snapshot.deliveredEnergyKwh()).isNull();
        assertThat(snapshot.measurementFreshness()).isEqualTo(StatusFreshness.UNKNOWN);
        assertThat(snapshot.estimateStatus()).isEqualTo(EstimateStatus.UNAVAILABLE);
        assertThat(snapshot.unknownFields()).contains(
                "deliveredEnergyKwh", "latestPowerKw", "socPercent", "lastSampledAt", "estimatedCostLkr"
        );
    }

    @Test
    void staleWhenLastSampleOlderThanThreshold() {
        LiveSessionSnapshot snapshot = service.project(
                activeTxn(),
                List.of(
                        register(1, "2026-12-01T05:00:00Z", "10000"),
                        register(2, "2026-12-01T05:07:00Z", "11000")
                ),
                "driver-1",
                NOW,
                null
        );

        assertThat(snapshot.measurementFreshness()).isEqualTo(StatusFreshness.STALE);
        assertThat(snapshot.deliveredEnergyStatus()).isEqualTo(DeliveredEnergyStatus.KNOWN);
    }

    @Test
    void endedSessionUsesEndedAtForElapsed() {
        ChargingTransaction ended = new ChargingTransaction(
                "STATION-1",
                "txn-1",
                1,
                1,
                TransactionStatus.ENDED,
                START,
                Instant.parse("2026-12-01T05:05:00Z"),
                4
        );

        LiveSessionSnapshot snapshot = service.project(
                ended,
                List.of(
                        register(1, "2026-12-01T05:00:00Z", "10000"),
                        register(2, "2026-12-01T05:05:00Z", "12000")
                ),
                "driver-1",
                NOW,
                null
        );

        assertThat(snapshot.elapsed()).isEqualTo(Duration.ofMinutes(5));
        assertThat(snapshot.lifecycleStatus()).isEqualTo(TransactionStatus.ENDED);
    }

    private static ChargingTransaction activeTxn() {
        return new ChargingTransaction(
                "STATION-1",
                "txn-1",
                1,
                1,
                TransactionStatus.ACTIVE,
                START,
                null,
                4
        );
    }

    private static TransactionMeterSample register(int seq, String at, String wh) {
        return new TransactionMeterSample(
                "STATION-1", "txn-1", seq, Instant.parse(at), new BigDecimal(wh),
                DeliveredEnergyCalculator.REGISTER, "Sample.Periodic", null, "Outlet", "Wh", 0
        );
    }

    private static TransactionMeterSample power(int seq, String at, String watts) {
        return new TransactionMeterSample(
                "STATION-1", "txn-1", seq, Instant.parse(at), new BigDecimal(watts),
                "Power.Active.Import", "Sample.Periodic", null, "Outlet", "W", 0
        );
    }

    private static TransactionMeterSample soc(int seq, String at, String percent) {
        return new TransactionMeterSample(
                "STATION-1", "txn-1", seq, Instant.parse(at), new BigDecimal(percent),
                "SoC", "Sample.Periodic", null, "EV", "Percent", 0
        );
    }
}
