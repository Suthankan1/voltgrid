package com.voltgrid.station.application.discovery;

import com.voltgrid.station.application.InvalidPageSizeException;
import com.voltgrid.station.application.PageResult;
import com.voltgrid.station.domain.ConnectorStatus;
import com.voltgrid.station.domain.discovery.DiscoveredSite;
import com.voltgrid.station.domain.discovery.DiscoveryAvailability;
import com.voltgrid.station.domain.discovery.DiscoveryConnectorCandidate;
import com.voltgrid.station.domain.discovery.DiscoveryFilters;
import com.voltgrid.station.domain.discovery.DiscoverySiteCandidate;
import com.voltgrid.station.domain.discovery.DiscoveryViewport;
import com.voltgrid.station.domain.discovery.MapProviderMode;
import com.voltgrid.station.domain.freshness.StatusFreshness;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StationDiscoveryQueryServiceTests {

    private final StationDiscoveryQueryService service = new StationDiscoveryQueryService();

    private static final DiscoveryViewport COLOMBO = new DiscoveryViewport(
            bd("6.8"), bd("79.8"), bd("7.0"), bd("80.0")
    );

    @Test
    void mapProviderRemainsDisabled() {
        assertThat(service.mapProviderMode()).isEqualTo(MapProviderMode.DISABLED);
    }

    @Test
    void omitsSitesWithoutCoordinatesAndInactiveSites() {
        List<DiscoverySiteCandidate> candidates = List.of(
                site("s-unknown", "ACTIVE", null, null, connector("AC", "CCS", ConnectorStatus.AVAILABLE, StatusFreshness.FRESH)),
                site("s-private", "INACTIVE", bd("6.9"), bd("79.9"), connector("AC", "CCS", ConnectorStatus.AVAILABLE, StatusFreshness.FRESH)),
                site("s-public", "ACTIVE", bd("6.9"), bd("79.9"), connector("AC", "CCS", ConnectorStatus.AVAILABLE, StatusFreshness.FRESH))
        );

        PageResult<DiscoveredSite> page = service.discover(candidates, COLOMBO, DiscoveryFilters.none(), 0, 20);

        assertThat(page.content()).extracting(DiscoveredSite::siteId).containsExactly("s-public");
        assertThat(page.content().getFirst().listAccessible()).isTrue();
        assertThat(page.content().getFirst().availability()).isEqualTo(DiscoveryAvailability.DEFINITIVELY_AVAILABLE);
    }

    @Test
    void staleAvailabilityIsNeverDefinitive() {
        List<DiscoverySiteCandidate> candidates = List.of(
                site("s-stale", "ACTIVE", bd("6.91"), bd("79.91"),
                        connector("DC", "CCS", ConnectorStatus.AVAILABLE, StatusFreshness.STALE))
        );

        PageResult<DiscoveredSite> all = service.discover(candidates, COLOMBO, DiscoveryFilters.none(), 0, 10);
        assertThat(all.content()).hasSize(1);
        assertThat(all.content().getFirst().availability()).isEqualTo(DiscoveryAvailability.STALE);

        PageResult<DiscoveredSite> definitiveOnly = service.discover(
                candidates,
                COLOMBO,
                new DiscoveryFilters(null, null, null, true, null),
                0,
                10
        );
        assertThat(definitiveOnly.content()).isEmpty();
    }

    @Test
    void filtersByPowerTypeConnectorAndAccessibility() {
        List<DiscoverySiteCandidate> candidates = List.of(
                site("s-ac", "ACTIVE", bd("6.92"), bd("79.92"), "ACCESSIBLE",
                        connector("AC", "Type2", ConnectorStatus.AVAILABLE, StatusFreshness.FRESH, bd("7"))),
                site("s-dc", "ACTIVE", bd("6.93"), bd("79.93"), "UNKNOWN",
                        connector("DC", "CCS", ConnectorStatus.AVAILABLE, StatusFreshness.FRESH, bd("50")))
        );

        PageResult<DiscoveredSite> page = service.discover(
                candidates,
                COLOMBO,
                new DiscoveryFilters("DC", "CCS", null, false, bd("40")),
                0,
                10
        );

        assertThat(page.content()).extracting(DiscoveredSite::siteId).containsExactly("s-dc");
    }

    @Test
    void emptyResultsAndPaginationBounds() {
        PageResult<DiscoveredSite> empty = service.discover(List.of(), COLOMBO, DiscoveryFilters.none(), 0, 10);
        assertThat(empty.content()).isEmpty();
        assertThat(empty.totalElements()).isZero();

        List<DiscoverySiteCandidate> many = List.of(
                site("s-a", "ACTIVE", bd("6.90"), bd("79.90"), connector("AC", "Type2", ConnectorStatus.AVAILABLE, StatusFreshness.FRESH)),
                site("s-b", "ACTIVE", bd("6.91"), bd("79.91"), connector("AC", "Type2", ConnectorStatus.AVAILABLE, StatusFreshness.FRESH)),
                site("s-c", "ACTIVE", bd("6.92"), bd("79.92"), connector("AC", "Type2", ConnectorStatus.AVAILABLE, StatusFreshness.FRESH))
        );
        PageResult<DiscoveredSite> page0 = service.discover(many, COLOMBO, DiscoveryFilters.none(), 0, 2);
        assertThat(page0.content()).extracting(DiscoveredSite::siteId).containsExactly("s-a", "s-b");
        assertThat(page0.hasNext()).isTrue();
        PageResult<DiscoveredSite> page1 = service.discover(many, COLOMBO, DiscoveryFilters.none(), 1, 2);
        assertThat(page1.content()).extracting(DiscoveredSite::siteId).containsExactly("s-c");
        assertThat(page1.hasNext()).isFalse();

        assertThatThrownBy(() -> service.discover(many, COLOMBO, DiscoveryFilters.none(), 0, 500))
                .isInstanceOf(InvalidPageSizeException.class);
        assertThatThrownBy(() -> service.discover(many, COLOMBO, DiscoveryFilters.none(), 0, 101))
                .isInstanceOf(InvalidPageSizeException.class);
    }

    @Test
    void rejectsInvalidViewport() {
        assertThatThrownBy(() -> new DiscoveryViewport(bd("7"), bd("79.8"), bd("6.8"), bd("80")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DiscoveryViewport(bd("0"), bd("0"), bd("11"), bd("1")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("span");
    }

    @Test
    void outOfViewportSitesAreExcluded() {
        List<DiscoverySiteCandidate> candidates = List.of(
                site("outside", "ACTIVE", bd("8.0"), bd("81.0"),
                        connector("AC", "Type2", ConnectorStatus.AVAILABLE, StatusFreshness.FRESH))
        );
        assertThat(service.discover(candidates, COLOMBO, DiscoveryFilters.none(), 0, 10).content()).isEmpty();
    }

    private static DiscoverySiteCandidate site(
            String id,
            String status,
            BigDecimal lat,
            BigDecimal lng,
            DiscoveryConnectorCandidate connector
    ) {
        return site(id, status, lat, lng, "UNKNOWN", connector);
    }

    private static DiscoverySiteCandidate site(
            String id,
            String status,
            BigDecimal lat,
            BigDecimal lng,
            String accessibility,
            DiscoveryConnectorCandidate connector
    ) {
        return new DiscoverySiteCandidate(
                id, "org-1", "Site " + id, status, lat, lng, accessibility, List.of(connector)
        );
    }

    private static DiscoveryConnectorCandidate connector(
            String power,
            String standard,
            ConnectorStatus status,
            StatusFreshness freshness
    ) {
        return connector(power, standard, status, freshness, bd("22"));
    }

    private static DiscoveryConnectorCandidate connector(
            String power,
            String standard,
            ConnectorStatus status,
            StatusFreshness freshness,
            BigDecimal ratedKw
    ) {
        return new DiscoveryConnectorCandidate(
                "STATION-1", 1, 1, status, freshness, power, standard, ratedKw
        );
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
