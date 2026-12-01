package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.reservation.ReservationService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.reservation.Reservation;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.time.Instant;
import java.util.List;

/**
 * DRV-08 reservation GraphQL surface.
 * Local REQUESTED/PENDING holds never claim charger confirmation while DISABLED.
 */
@Controller
public class ReservationGraphQlController {

    private final ReservationService reservationService;
    private final TenantAuthorizationService tenantAuthorizationService;

    public ReservationGraphQlController(
            ReservationService reservationService,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.reservationService = reservationService;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public ReservationGateStatusView reservationGateStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
        requireCurrentUserId(org);
        return ReservationGateStatusView.current();
    }

    @QueryMapping
    public List<ReservationView> driverReservations(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
        String driverId = requireCurrentUserId(org);
        return reservationService.listOwned(org, driverId).stream()
                .map(ReservationView::from)
                .toList();
    }

    @QueryMapping
    public ReservationView driverReservation(
            @Argument String organizationId,
            @Argument String reservationId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
        String driverId = requireCurrentUserId(org);
        Reservation reservation = reservationService.findOwned(org, reservationId, driverId)
                .orElseThrow(() -> TenantAccessDeniedException.of(
                        "Reservation not found or not owned",
                        "ACCESS_DENIED",
                        org,
                        "RESERVATION",
                        reservationId,
                        Permission.SESSION_READ.name()
                ));
        return ReservationView.from(reservation);
    }

    @MutationMapping
    public ReservationView requestReservation(@Argument RequestReservationInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.DRIVER_COMMAND);
        String driverId = requireCurrentUserId(org);
        if (input.evseId() == null || input.evseId() <= 0) {
            throw new IllegalArgumentException("evseId must be > 0");
        }
        return ReservationView.from(reservationService.request(
                org,
                driverId,
                input.stationId(),
                input.evseId(),
                Instant.parse(input.windowStart()),
                Instant.parse(input.windowEnd()),
                input.idempotencyKey(),
                Boolean.TRUE.equals(input.capabilityOk())
        ));
    }

    @MutationMapping
    public ReservationView cancelReservation(@Argument CancelReservationInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.DRIVER_COMMAND);
        String driverId = requireCurrentUserId(org);
        reservationService.findOwned(org, input.reservationId(), driverId)
                .orElseThrow(() -> TenantAccessDeniedException.of(
                        "Reservation not found or not owned",
                        "ACCESS_DENIED",
                        org,
                        "RESERVATION",
                        input.reservationId(),
                        Permission.DRIVER_COMMAND.name()
                ));
        return ReservationView.from(reservationService.cancel(
                input.reservationId(),
                driverId,
                input.reason()
        ));
    }

    private static String requireCurrentUserId(String organizationId) {
        AuthenticatedUser user = SecurityContext.get();
        if (user == null || user.userId() == null || user.userId().isBlank()) {
            throw TenantAccessDeniedException.of(
                    "Authenticated driver required",
                    "ACCESS_DENIED",
                    organizationId,
                    "ORGANIZATION",
                    organizationId,
                    Permission.SESSION_READ.name()
            );
        }
        return user.userId();
    }
}
