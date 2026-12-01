package com.voltgrid.station.application.tariff;

import com.voltgrid.station.domain.tariff.RoundingPolicy;
import com.voltgrid.station.domain.tariff.TariffComponent;
import com.voltgrid.station.domain.tariff.TariffComponentType;
import com.voltgrid.station.domain.tariff.TariffScope;
import com.voltgrid.station.domain.tariff.TariffStatus;
import com.voltgrid.station.domain.tariff.TariffVersion;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TariffVersionSelectorTests {

    private static final ZoneId COLOMBO = ZoneId.of("Asia/Colombo");
    private final TariffVersionSelector selector = new TariffVersionSelector();

    @Test
    void prefersEvseOverSiteOverOrganization() {
        Instant at = Instant.parse("2026-12-01T05:00:00Z");
        List<TariffVersion> candidates = List.of(
                version("org", TariffScope.ORGANIZATION, null, null, null, 1, at.minusSeconds(3600), "50"),
                version("site", TariffScope.SITE, "site-1", null, null, 1, at.minusSeconds(3600), "60"),
                version("evse", TariffScope.EVSE, "site-1", "STATION-1", 2, 1, at.minusSeconds(3600), "70")
        );

        assertThat(selector.select(candidates, "org-1", "site-1", "STATION-1", 2, at))
                .get()
                .extracting(TariffVersion::id)
                .isEqualTo("evse");
        assertThat(selector.select(candidates, "org-1", "site-1", "STATION-1", 9, at))
                .get()
                .extracting(TariffVersion::id)
                .isEqualTo("site");
        assertThat(selector.select(candidates, "org-1", "other-site", "STATION-1", 2, at))
                .get()
                .extracting(TariffVersion::id)
                .isEqualTo("org");
    }

    @Test
    void asiaColomboMidnightBoundaryUsesInstantWindow() {
        Instant startOfDayColombo = LocalDate.of(2026, 12, 1)
                .atStartOfDay(COLOMBO)
                .toInstant();
        Instant justBefore = startOfDayColombo.minusSeconds(1);
        Instant justAfter = startOfDayColombo;

        TariffVersion nextDay = version(
                "v2",
                TariffScope.ORGANIZATION,
                null,
                null,
                null,
                2,
                startOfDayColombo,
                "100"
        );
        TariffVersion previous = new TariffVersion(
                "v1",
                "org-1",
                null,
                null,
                null,
                TariffScope.ORGANIZATION,
                1,
                TariffVersion.CURRENCY_LKR,
                TariffVersion.DEFAULT_TIMEZONE,
                RoundingPolicy.HALF_UP_SCALE_2,
                startOfDayColombo.minusSeconds(86_400),
                startOfDayColombo,
                TariffStatus.ACTIVE,
                List.of(new TariffComponent(TariffComponentType.SESSION, new BigDecimal("50.00"), null)),
                "tester",
                startOfDayColombo.minusSeconds(86_400)
        );

        List<TariffVersion> candidates = List.of(previous, nextDay);

        assertThat(selector.select(candidates, "org-1", null, null, null, justBefore))
                .get()
                .extracting(TariffVersion::id)
                .isEqualTo("v1");
        assertThat(selector.select(candidates, "org-1", null, null, null, justAfter))
                .get()
                .extracting(TariffVersion::id)
                .isEqualTo("v2");
    }

    @Test
    void higherVersionWinsWithinSameScope() {
        Instant at = Instant.parse("2026-12-01T05:00:00Z");
        List<TariffVersion> candidates = List.of(
                version("old", TariffScope.ORGANIZATION, null, null, null, 1, at.minusSeconds(7200), "10"),
                version("new", TariffScope.ORGANIZATION, null, null, null, 2, at.minusSeconds(3600), "20")
        );

        assertThat(selector.select(candidates, "org-1", null, null, null, at))
                .get()
                .extracting(TariffVersion::id)
                .isEqualTo("new");
    }

    private static TariffVersion version(
            String id,
            TariffScope scope,
            String siteId,
            String stationId,
            Integer evseId,
            int version,
            Instant effectiveFrom,
            String sessionPrice
    ) {
        return new TariffVersion(
                id,
                "org-1",
                siteId,
                stationId,
                evseId,
                scope,
                version,
                TariffVersion.CURRENCY_LKR,
                TariffVersion.DEFAULT_TIMEZONE,
                RoundingPolicy.HALF_UP_SCALE_2,
                effectiveFrom,
                null,
                TariffStatus.ACTIVE,
                List.of(new TariffComponent(
                        TariffComponentType.SESSION,
                        new BigDecimal(sessionPrice),
                        null
                )),
                "tester",
                effectiveFrom
        );
    }
}
