package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.reservation.ReservationService;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.reservation.Reservation;
import com.voltgrid.station.domain.reservation.ReservationStatus;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(ReservationGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class ReservationGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private ReservationService reservationService;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-a");
        SecurityContext.set(new AuthenticatedUser("drv-1", "drv@voltgrid.lk", Set.of("DRIVER"), "org-a"));
        when(reservationService.chargerConfirmedMode())
                .thenReturn(com.voltgrid.station.domain.reservation.ChargerConfirmedReservationMode.DISABLED);
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportChargerConfirmedDisabled() {
        graphQlTester.document("""
                query {
                  reservationGateStatus(organizationId: "org-a") {
                    chargerConfirmedMode
                    chargerConfirmedEnabled
                    paymentCaptureEnabled
                    defaultFeeDisclosure
                  }
                }
                """)
                .execute()
                .path("reservationGateStatus.chargerConfirmedMode").entity(String.class).isEqualTo("DISABLED")
                .path("reservationGateStatus.chargerConfirmedEnabled").entity(Boolean.class).isEqualTo(false)
                .path("reservationGateStatus.paymentCaptureEnabled").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.SESSION_READ);
    }

    @Test
    void shouldListOwnedReservationsWithoutChargerClaim() {
        when(reservationService.listOwned("org-a", "drv-1")).thenReturn(List.of(sample()));

        graphQlTester.document("""
                query {
                  driverReservations(organizationId: "org-a") {
                    id
                    status
                    chargerConfirmed
                    feeDisclosure
                  }
                }
                """)
                .execute()
                .path("driverReservations[0].id").entity(String.class).isEqualTo("rsv_1")
                .path("driverReservations[0].status").entity(String.class).isEqualTo("REQUESTED")
                .path("driverReservations[0].chargerConfirmed").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void shouldRequestLocalHoldWithoutChargerConfirmation() {
        when(reservationService.request(
                eq("org-a"), eq("drv-1"), eq("st-1"), anyInt(), any(), any(), eq("idem-1"), anyBoolean()
        )).thenReturn(sample());

        graphQlTester.document("""
                mutation {
                  requestReservation(input: {
                    organizationId: "org-a"
                    stationId: "st-1"
                    evseId: 1
                    windowStart: "2026-12-01T10:00:00Z"
                    windowEnd: "2026-12-01T10:30:00Z"
                    idempotencyKey: "idem-1"
                    capabilityOk: true
                  }) {
                    id
                    status
                    chargerConfirmed
                  }
                }
                """)
                .execute()
                .path("requestReservation.id").entity(String.class).isEqualTo("rsv_1")
                .path("requestReservation.status").entity(String.class).isEqualTo("REQUESTED")
                .path("requestReservation.chargerConfirmed").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.DRIVER_COMMAND);
    }

    @Test
    void shouldCancelOwnedReservation() {
        when(reservationService.findOwned("org-a", "rsv_1", "drv-1")).thenReturn(Optional.of(sample()));
        when(reservationService.cancel("rsv_1", "drv-1", "changed plans"))
                .thenReturn(new Reservation(
                        "rsv_1", "org-a", "drv-1", "st-1", 1,
                        ReservationStatus.CANCELED,
                        Instant.parse("2026-12-01T10:00:00Z"),
                        Instant.parse("2026-12-01T10:30:00Z"),
                        Instant.parse("2026-12-01T10:15:00Z"),
                        "idem-1",
                        ReservationService.DEFAULT_FEE_DISCLOSURE,
                        "changed plans",
                        true,
                        Instant.parse("2026-12-01T09:00:00Z"),
                        Instant.parse("2026-12-01T09:05:00Z")
                ));

        graphQlTester.document("""
                mutation {
                  cancelReservation(input: {
                    organizationId: "org-a"
                    reservationId: "rsv_1"
                    reason: "changed plans"
                  }) {
                    id
                    status
                    cancellationReason
                    chargerConfirmed
                  }
                }
                """)
                .execute()
                .path("cancelReservation.status").entity(String.class).isEqualTo("CANCELED")
                .path("cancelReservation.cancellationReason").entity(String.class).isEqualTo("changed plans")
                .path("cancelReservation.chargerConfirmed").entity(Boolean.class).isEqualTo(false);
    }

    private static Reservation sample() {
        return new Reservation(
                "rsv_1", "org-a", "drv-1", "st-1", 1,
                ReservationStatus.REQUESTED,
                Instant.parse("2026-12-01T10:00:00Z"),
                Instant.parse("2026-12-01T10:30:00Z"),
                Instant.parse("2026-12-01T10:15:00Z"),
                "idem-1",
                ReservationService.DEFAULT_FEE_DISCLOSURE,
                null,
                true,
                Instant.parse("2026-12-01T09:00:00Z"),
                Instant.parse("2026-12-01T09:00:00Z")
        );
    }
}
