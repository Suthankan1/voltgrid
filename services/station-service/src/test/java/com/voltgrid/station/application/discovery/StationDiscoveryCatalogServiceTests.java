package com.voltgrid.station.application.discovery;

import com.voltgrid.station.application.StationConnectorReader;
import com.voltgrid.station.application.StationQueryService;
import com.voltgrid.station.application.freshness.ConnectorStatusFreshnessEvaluator;
import com.voltgrid.station.domain.ChargingStation;
import com.voltgrid.station.domain.ConnectorStatus;
import com.voltgrid.station.domain.StationConnector;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.domain.discovery.DiscoverySiteCandidate;
import com.voltgrid.station.domain.freshness.StatusFreshness;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StationDiscoveryCatalogServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T15:30:00Z");

    @Mock
    private SiteJpaRepository siteRepository;

    @Mock
    private StationQueryService stationQueryService;

    @Mock
    private StationConnectorReader connectorReader;

    private StationDiscoveryCatalogService catalog;

    @BeforeEach
    void setUp() {
        catalog = new StationDiscoveryCatalogService(
                siteRepository,
                stationQueryService,
                connectorReader,
                new ConnectorStatusFreshnessEvaluator(600, 120),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void buildsCandidatesFromSitesStationsAndConnectors() {
        SiteEntity site = new SiteEntity("site-1", "org-1", "Colombo Hub", "ACTIVE");
        site.replaceGeospatialMetadata(
                new BigDecimal("6.91"),
                new BigDecimal("79.86"),
                "MANUAL",
                NOW,
                "Asia/Colombo",
                null,
                null,
                "ACCESSIBLE",
                1
        );
        when(siteRepository.findByOrganizationId("org-1")).thenReturn(List.of(site));
        when(stationQueryService.findByOrganizationId("org-1")).thenReturn(List.of(
                new ChargingStation("STA-1", "Bay 1", StationStatus.ONLINE, null, "org-1", "site-1")
        ));
        when(connectorReader.findByStationId("STA-1")).thenReturn(List.of(
                new StationConnector(
                        "STA-1",
                        1,
                        1,
                        ConnectorStatus.AVAILABLE,
                        NOW.minusSeconds(30),
                        "CCS",
                        "DC",
                        null,
                        new BigDecimal("50"),
                        null,
                        null,
                        null,
                        1
                )
        ));

        List<DiscoverySiteCandidate> candidates = catalog.listCandidates("org-1");

        assertThat(candidates).hasSize(1);
        assertThat(candidates.getFirst().siteId()).isEqualTo("site-1");
        assertThat(candidates.getFirst().hasKnownCoordinates()).isTrue();
        assertThat(candidates.getFirst().connectors()).hasSize(1);
        assertThat(candidates.getFirst().connectors().getFirst().freshness()).isEqualTo(StatusFreshness.FRESH);
        assertThat(candidates.getFirst().connectors().getFirst().powerType()).isEqualTo("DC");
    }
}
