package com.voltgrid.operations.application.sla;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.domain.sla.PublicUptimeClaimMode;
import com.voltgrid.operations.domain.sla.SlaMetricType;
import com.voltgrid.operations.domain.sla.SlaScopeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class SlaAnalyticsServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private SlaAnalyticsService service;

    @BeforeEach
    void setUp() {
        service = new SlaAnalyticsService(new InMemorySlaAnalyticsStore(), CLOCK);
    }

    @Test
    void publicUptimeClaimsStayDisabledAndZeroDenominatorIsInsufficient() {
        assertThat(service.publicUptimeClaimMode()).isEqualTo(PublicUptimeClaimMode.DISABLED);

        var window = service.openWindow(
                "org-a", SlaScopeType.TENANT, null,
                NOW.minusSeconds(3600), NOW, "Asia/Colombo"
        );
        var zero = service.computeRatioMetric(
                window.id(), SlaMetricType.AVAILABILITY, 0, 0, "no telemetry"
        );
        assertThat(zero.insufficientData()).isTrue();
        assertThat(zero.ratioBps()).isNull();
        assertThat(zero.claimedRatioBps()).isEmpty();
        assertThat(service.mayPublishPublicUptimeClaim(zero)).isFalse();

        var ok = service.computeRatioMetric(
                window.id(), SlaMetricType.SUCCESSFUL_START_RATIO, 8, 10, "receipts"
        );
        assertThat(ok.insufficientData()).isFalse();
        assertThat(ok.ratioBps()).isEqualTo(8000);
        assertThat(service.mayPublishPublicUptimeClaim(ok)).isFalse();
    }

    @Test
    void fixtureStoreKeepsThePersistentMetricIdAndMovesTheComputedTime() {
        var store = new InMemorySlaAnalyticsStore();
        var initial = new SlaAnalyticsService(store, CLOCK);
        var window = initial.openWindow("org-a", SlaScopeType.TENANT, null, NOW.minusSeconds(60), NOW, "UTC");
        var metric = initial.computeRatioMetric(window.id(), SlaMetricType.AVAILABILITY, 0, 0, "empty");
        var cursor = new CollectionPosition(metric.computedAt(), metric.id());
        assertThat(store.listMetricPage("org-a", cursor, 1)).isEmpty();

        var later = new SlaAnalyticsService(store, Clock.fixed(NOW.plusSeconds(1), ZoneOffset.UTC));
        var recomputed = later.computeRatioMetric(window.id(), SlaMetricType.AVAILABILITY, 1, 1, "sample");
        assertThat(recomputed.id()).isEqualTo(metric.id());
        assertThat(store.listMetricPage("org-a", cursor, 1)).containsExactly(recomputed);
        assertThat(store.listMetricPage("org-b", cursor, 1)).isEmpty();
    }

    @Test
    void computesStaleRateAndMttrWithInsufficientOutages() {
        var window = service.openWindow(
                "org-a", SlaScopeType.SITE, "site-1",
                NOW.minusSeconds(7200), NOW, "Asia/Colombo"
        );
        var stale = service.computeRatioMetric(
                window.id(), SlaMetricType.STALE_RATE, 2, 50, "status projection"
        );
        assertThat(stale.ratioBps()).isEqualTo(400);

        var mttrEmpty = service.computeMttr(window.id(), 0, 0, "no outages");
        assertThat(mttrEmpty.insufficientData()).isTrue();
        assertThat(mttrEmpty.numerator()).isEqualTo(0);

        var mttr = service.computeMttr(window.id(), 900, 3, "ticket closes");
        assertThat(mttr.insufficientData()).isFalse();
        assertThat(mttr.numerator()).isEqualTo(300);
        assertThat(mttr.denominator()).isEqualTo(3);
    }
}
