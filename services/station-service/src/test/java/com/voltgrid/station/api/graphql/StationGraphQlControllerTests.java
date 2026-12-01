package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.StationAlreadyExistsException;
import com.voltgrid.station.application.StationConnectorQueryService;
import com.voltgrid.station.application.StationQueryService;
import com.voltgrid.station.application.StationRegistrationService;
import com.voltgrid.station.application.command.RemoteStationCommandService;
import com.voltgrid.station.application.freshness.ConnectorStatusFreshnessEvaluator;
import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.application.security.StationCredentialService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.ChargingStation;
import com.voltgrid.station.domain.ConnectorStatus;
import com.voltgrid.station.domain.StationConnector;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationMembershipJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteJpaRepository;
import com.voltgrid.station.messaging.outbox.OutboxQuarantineReplayService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(StationGraphQlController.class)
@Import({
        StationGraphQlExceptionHandler.class,
        ConnectorStatusFreshnessEvaluator.class,
        StationGraphQlControllerTests.FixedClockConfiguration.class
})
class StationGraphQlControllerTests {

    @TestConfiguration
    static class FixedClockConfiguration {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-09-08T15:05:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private StationQueryService stationQueryService;

    @MockitoBean
    private StationRegistrationService stationRegistrationService;

    @MockitoBean
    private StationConnectorQueryService connectorQueryService;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @MockitoBean
    private OrganizationJpaRepository organizationRepository;

    @MockitoBean
    private SiteJpaRepository siteRepository;

    @MockitoBean
    private OrganizationMembershipJpaRepository membershipRepository;

    @MockitoBean
    private StationCredentialService credentialService;

    @MockitoBean
    private AdministrativeAuditService auditService;

    @MockitoBean
    private RemoteStationCommandService remoteStationCommandService;

    @MockitoBean
    private OutboxQuarantineReplayService outboxQuarantineReplayService;

    @MockitoBean
    private com.voltgrid.station.application.command.DriverRemoteCommandService driverRemoteCommandService;

    @MockitoBean
    private com.voltgrid.station.application.discovery.StationDiscoveryCatalogService discoveryCatalogService;

    @MockitoBean
    private com.voltgrid.station.application.discovery.StationDiscoveryQueryService discoveryQueryService;

    @MockitoBean
    private com.voltgrid.station.application.site.SiteGeospatialValidator siteGeospatialValidator;

    @MockitoBean
    private com.voltgrid.station.infrastructure.persistence.jpa.StationConnectorJpaRepository stationConnectorRepository;

    @MockitoBean
    private com.voltgrid.station.application.evse.ConnectorCapabilityValidator connectorCapabilityValidator;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any()))
                .thenReturn("org_voltgrid_default");
    }

    @Test
    void shouldListStations() {
        when(stationQueryService.findByOrganizationId(eq("org_voltgrid_default"), anyInt(), anyInt()))
                .thenReturn(
                        List.of(
                                new ChargingStation(
                                        "STATION-001",
                                        "Colombo Central",
                                        StationStatus.ONLINE
                                )
                        )
                );

        var response = graphQlTester.document("""
                query {
                    stations {
                        id
                        name
                        status
                    }
                }
                """)
                .execute();

        response.path("stations[0].id").entity(String.class).isEqualTo("STATION-001");
        response.path("stations[0].name").entity(String.class).isEqualTo("Colombo Central");
        response.path("stations[0].status").entity(String.class).isEqualTo("ONLINE");
    }

    @Test
    void shouldGetStationById() {
        when(stationQueryService.findByIdAndOrganizationId("STATION-001", "org_voltgrid_default"))
                .thenReturn(
                        Optional.of(
                                new ChargingStation(
                                        "STATION-001",
                                        "Colombo Central",
                                        StationStatus.ONLINE
                                )
                        )
                );

        var response = graphQlTester.document("""
                query {
                    station(id: "STATION-001") {
                        id
                        name
                        status
                    }
                }
                """)
                .execute();

        response.path("station.id").entity(String.class).isEqualTo("STATION-001");
        response.path("station.name").entity(String.class).isEqualTo("Colombo Central");
        response.path("station.status").entity(String.class).isEqualTo("ONLINE");
    }

    @Test
    void shouldRegisterStation() {
        when(stationRegistrationService.register("STATION-002", "Kandy Express", "org_voltgrid_default", null))
                .thenReturn(
                        new ChargingStation(
                                "STATION-002",
                                "Kandy Express",
                                StationStatus.OFFLINE
                        )
                );

        var response = graphQlTester.document("""
                mutation {
                    registerStation(input: {
                        id: "STATION-002"
                        name: "Kandy Express"
                    }) {
                        id
                        name
                        status
                    }
                }
                """)
                .execute();

        response.path("registerStation.id").entity(String.class).isEqualTo("STATION-002");
        response.path("registerStation.name").entity(String.class).isEqualTo("Kandy Express");
        response.path("registerStation.status").entity(String.class).isEqualTo("OFFLINE");
    }

    @Test
    void recordsDeniedAdministrativeAuditThroughGraphQlExceptionHandler() {
        SecurityContext.set(new AuthenticatedUser("operator-1", "operator@example.test", Set.of(), "org_voltgrid_default"));
        try {
            doThrow(TenantAccessDeniedException.of(
                    "Organization permission denied",
                    "ACCESS_DENIED",
                    "org_voltgrid_default",
                    "ORGANIZATION",
                    "org_voltgrid_default",
                    Permission.STATION_READ.name()
            )).when(tenantAuthorizationService).assertAuthorized("org_voltgrid_default", Permission.STATION_READ);

            graphQlTester.document("""
                    query {
                        stations {
                            id
                        }
                    }
                    """)
                    .execute()
                    .errors()
                    .satisfy(errors -> {
                        org.assertj.core.api.Assertions.assertThat(errors).hasSize(1);
                        org.assertj.core.api.Assertions.assertThat(errors.get(0).getMessage())
                                .isEqualTo("Organization permission denied");
                    });

            verify(auditService).recordDeniedEvent(
                    eq("ACCESS_DENIED"),
                    eq("operator-1"),
                    eq("USER"),
                    eq("org_voltgrid_default"),
                    eq("ORGANIZATION"),
                    eq("org_voltgrid_default"),
                    eq("STATION_READ"),
                    eq("Organization permission denied"),
                    isNull()
            );
        } finally {
            SecurityContext.clear();
        }
    }

    @Test
    void shouldFailWhenStationAlreadyExists() {
        when(stationRegistrationService.register("STATION-001", "Colombo Central", "org_voltgrid_default", null))
                .thenThrow(
                        new StationAlreadyExistsException("STATION-001")
                );

        graphQlTester.document("""
                mutation {
                    registerStation(input: {
                        id: "STATION-001"
                        name: "Colombo Central"
                    }) {
                        id
                    }
                }
                """)
                .execute()
                .errors()
                .satisfy(errors -> {
                    org.assertj.core.api.Assertions.assertThat(errors).hasSize(1);
                    org.assertj.core.api.Assertions.assertThat(errors.get(0).getMessage())
                            .isEqualTo("Station already exists: STATION-001");
                });
    }

    @Test
    void shouldListStationConnectors() {
        var timestamp = Instant.parse("2026-09-08T15:00:00Z");

        when(stationQueryService.findByIdAndOrganizationId("STATION-001", "org_voltgrid_default"))
                .thenReturn(Optional.of(new ChargingStation("STATION-001", "Colombo Central", StationStatus.ONLINE)));
        when(connectorQueryService.findByStationId("STATION-001"))
                .thenReturn(
                        List.of(
                                new StationConnector(
                                        "STATION-001",
                                        1,
                                        1,
                                        ConnectorStatus.AVAILABLE,
                                        timestamp
                                ),
                                new StationConnector(
                                        "STATION-001",
                                        1,
                                        2,
                                        ConnectorStatus.OCCUPIED,
                                        timestamp
                                )
                        )
                );

        var response = graphQlTester.document("""
                query {
                    stationConnectors(stationId: "STATION-001") {
                        evseId
                        connectorId
                        status
                        statusUpdatedAt
                        statusFreshness
                        definitivelyAvailable
                    }
                }
                """)
                .execute();

        response.path("stationConnectors[0].evseId").entity(Integer.class).isEqualTo(1);
        response.path("stationConnectors[0].connectorId").entity(Integer.class).isEqualTo(1);
        response.path("stationConnectors[0].status").entity(String.class).isEqualTo("AVAILABLE");
        response.path("stationConnectors[0].statusUpdatedAt").entity(String.class).isEqualTo("2026-09-08T15:00:00Z");
        response.path("stationConnectors[0].statusFreshness").entity(String.class).isEqualTo("FRESH");
        response.path("stationConnectors[0].definitivelyAvailable").entity(Boolean.class).isEqualTo(true);

        response.path("stationConnectors[1].evseId").entity(Integer.class).isEqualTo(1);
        response.path("stationConnectors[1].connectorId").entity(Integer.class).isEqualTo(2);
        response.path("stationConnectors[1].status").entity(String.class).isEqualTo("OCCUPIED");
        response.path("stationConnectors[1].statusUpdatedAt").entity(String.class).isEqualTo("2026-09-08T15:00:00Z");
        response.path("stationConnectors[1].statusFreshness").entity(String.class).isEqualTo("FRESH");
        response.path("stationConnectors[1].definitivelyAvailable").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void shouldNotAdvertiseStaleConnectorAsDefinitivelyAvailable() {
        var staleTimestamp = Instant.parse("2026-09-08T14:50:00Z");

        when(stationQueryService.findByIdAndOrganizationId("STATION-001", "org_voltgrid_default"))
                .thenReturn(Optional.of(new ChargingStation("STATION-001", "Colombo Central", StationStatus.ONLINE)));
        when(connectorQueryService.findByStationId("STATION-001"))
                .thenReturn(List.of(
                        new StationConnector(
                                "STATION-001",
                                1,
                                1,
                                ConnectorStatus.AVAILABLE,
                                staleTimestamp
                        )
                ));

        var response = graphQlTester.document("""
                query {
                    stationConnectors(stationId: "STATION-001") {
                        status
                        statusFreshness
                        definitivelyAvailable
                    }
                }
                """)
                .execute();

        response.path("stationConnectors[0].status").entity(String.class).isEqualTo("AVAILABLE");
        response.path("stationConnectors[0].statusFreshness").entity(String.class).isEqualTo("STALE");
        response.path("stationConnectors[0].definitivelyAvailable").entity(Boolean.class).isEqualTo(false);
    }
}
