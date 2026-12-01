package com.voltgrid.station.application.routing;

import com.voltgrid.station.domain.routing.LicensedRoutingProviderMode;
import com.voltgrid.station.domain.routing.RoutePlanStatus;
import com.voltgrid.station.domain.routing.RouteStopFreshness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class RoutePlannerServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private RoutePlannerService service;

    @BeforeEach
    void setUp() {
        service = new RoutePlannerService(new InMemoryRoutePlannerStore(), CLOCK);
    }

    @Test
    void providerDisabledAndNeverGuaranteesSocOrAvailability() {
        assertThat(service.providerMode()).isEqualTo(LicensedRoutingProviderMode.DISABLED);

        var plan = service.plan(
                "org-a", "driver-1",
                bd("6.900000"), bd("79.850000"), bd("7.290000"), bd("80.630000"),
                "veh-1", "CCS2", true, true, true, RouteStopFreshness.UNKNOWN
        );
        assertThat(plan.status()).isEqualTo(RoutePlanStatus.PLANNED_SYNTHETIC);
        assertThat(plan.stops()).hasSize(1);
        assertThat(plan.uncertaintyNote()).contains("not guaranteed");
        assertThat(service.mayClaimGuaranteedArrivalSoc(plan)).isFalse();
        assertThat(service.mayClaimGuaranteedChargerAvailability(plan)).isFalse();
    }

    @Test
    void rejectsConsentIncompatibilityCoverageAndStale() {
        assertThat(service.plan(
                "org-a", "driver-1",
                bd("6.9"), bd("79.8"), bd("7.2"), bd("80.6"),
                null, "CCS2", false, true, true, RouteStopFreshness.FRESH
        ).status()).isEqualTo(RoutePlanStatus.REJECTED_NO_CONSENT);

        assertThat(service.plan(
                "org-a", "driver-1",
                bd("6.9"), bd("79.8"), bd("7.2"), bd("80.6"),
                "veh-1", "CHAdeMO", true, false, true, RouteStopFreshness.FRESH
        ).status()).isEqualTo(RoutePlanStatus.REJECTED_INCOMPATIBLE);

        assertThat(service.plan(
                "org-a", "driver-1",
                bd("6.9"), bd("79.8"), bd("7.2"), bd("80.6"),
                "veh-1", "CCS2", true, true, false, RouteStopFreshness.FRESH
        ).status()).isEqualTo(RoutePlanStatus.REJECTED_NO_COVERAGE);

        assertThat(service.plan(
                "org-a", "driver-1",
                bd("6.9"), bd("79.8"), bd("7.2"), bd("80.6"),
                "veh-1", "CCS2", true, true, true, RouteStopFreshness.STALE
        ).status()).isEqualTo(RoutePlanStatus.REJECTED_NO_COVERAGE);
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
