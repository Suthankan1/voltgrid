package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.InvalidPageSizeException;
import com.voltgrid.station.application.StationAlreadyExistsException;
import com.voltgrid.station.application.PlugAndChargeActivationDisabledException;
import com.voltgrid.station.application.command.UnsupportedStationCommandException;
import com.voltgrid.station.application.fleet.FleetAccessDeniedException;
import com.voltgrid.station.application.fleet.FleetFinanceDisabledException;
import com.voltgrid.station.application.fleet.InsufficientAllowanceException;
import com.voltgrid.station.application.settlement.RoamingExportDisabledException;
import com.voltgrid.station.application.host.CommissioningAccessDeniedException;
import com.voltgrid.station.application.host.HostFinanceDisabledException;
import com.voltgrid.station.application.host.HostSiteAccessDeniedException;
import com.voltgrid.station.application.host.InvalidCommissioningTransitionException;
import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.application.vehicle.VehicleAccessDeniedException;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import jakarta.validation.ConstraintViolationException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.web.bind.annotation.ControllerAdvice;

import java.util.Map;
import java.util.stream.Collectors;
import com.voltgrid.station.application.fleet.DuplicateReimbursementException;

@ControllerAdvice
public class StationGraphQlExceptionHandler {

    private final ObjectProvider<AdministrativeAuditService> auditService;

    public StationGraphQlExceptionHandler(ObjectProvider<AdministrativeAuditService> auditService) {
        this.auditService = auditService;
    }

    @GraphQlExceptionHandler
    public GraphQLError handleInvalidPageSize(
            GraphqlErrorBuilder<?> errorBuilder,
            InvalidPageSizeException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.BAD_REQUEST)
                .message(exception.getMessage())
                .extensions(Map.of("code", "INVALID_PAGE_SIZE"))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleDuplicateStation(
            GraphqlErrorBuilder<?> errorBuilder,
            StationAlreadyExistsException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.BAD_REQUEST)
                .message(exception.getMessage())
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleUnsupportedCommand(
            GraphqlErrorBuilder<?> errorBuilder,
            UnsupportedStationCommandException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.BAD_REQUEST)
                .message(exception.getMessage())
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleValidation(
            GraphqlErrorBuilder<?> errorBuilder,
            ConstraintViolationException exception
    ) {
        var message = exception.getConstraintViolations()
                .stream()
                .map(violation -> violation.getMessage())
                .sorted()
                .collect(Collectors.joining(", "));

        return errorBuilder
                .errorType(ErrorType.BAD_REQUEST)
                .message(message)
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleInvalidCommissioningTransition(
            GraphqlErrorBuilder<?> errorBuilder,
            InvalidCommissioningTransitionException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.BAD_REQUEST)
                .message(exception.getMessage())
                .extensions(Map.of("code", "INVALID_COMMISSIONING_TRANSITION"))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleCommissioningAccessDenied(
            GraphqlErrorBuilder<?> errorBuilder,
            CommissioningAccessDeniedException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.FORBIDDEN)
                .message(exception.getMessage())
                .extensions(Map.of("code", "COMMISSIONING_ACCESS_DENIED"))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleFleetFinanceDisabled(
            GraphqlErrorBuilder<?> errorBuilder,
            FleetFinanceDisabledException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.FORBIDDEN)
                .message(exception.getMessage())
                .extensions(Map.of(
                        "code", "FLEET_FINANCE_DISABLED",
                        "financeViewMode", exception.mode().name()
                ))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleFleetAccessDenied(
            GraphqlErrorBuilder<?> errorBuilder,
            FleetAccessDeniedException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.FORBIDDEN)
                .message(exception.getMessage())
                .extensions(Map.of("code", "FLEET_ACCESS_DENIED"))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleInsufficientAllowance(
            GraphqlErrorBuilder<?> errorBuilder,
            InsufficientAllowanceException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.BAD_REQUEST)
                .message(exception.getMessage())
                .extensions(Map.of("code", "INSUFFICIENT_ALLOWANCE"))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleDuplicateReimbursement(
            GraphqlErrorBuilder<?> errorBuilder,
            DuplicateReimbursementException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.BAD_REQUEST)
                .message(exception.getMessage())
                .extensions(Map.of("code", "DUPLICATE_REIMBURSEMENT"))
                .build();
    }

@GraphQlExceptionHandler
    public GraphQLError handlePlugAndChargeActivationDisabled(
            GraphqlErrorBuilder<?> errorBuilder,
            PlugAndChargeActivationDisabledException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.FORBIDDEN)
                .message(exception.getMessage())
                .extensions(Map.of(
                        "code", "PLUG_AND_CHARGE_ACTIVATION_DISABLED",
                        "activationMode", "DISABLED"
                ))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleRoamingExportDisabled(
            GraphqlErrorBuilder<?> errorBuilder,
            RoamingExportDisabledException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.FORBIDDEN)
                .message(exception.getMessage())
                .extensions(Map.of(
                        "code", "ROAMING_EXPORT_DISABLED",
                        "roamingExportMode", exception.mode().name()
                ))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleHostFinanceDisabled(
            GraphqlErrorBuilder<?> errorBuilder,
            HostFinanceDisabledException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.FORBIDDEN)
                .message(exception.getMessage())
                .extensions(Map.of(
                        "code", "HOST_FINANCE_DISABLED",
                        "financeViewMode", exception.mode().name()
                ))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleHostSiteAccessDenied(
            GraphqlErrorBuilder<?> errorBuilder,
            HostSiteAccessDeniedException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.FORBIDDEN)
                .message(exception.getMessage())
                .extensions(Map.of(
                        "code", "HOST_SITE_ACCESS_DENIED",
                        "organizationId", exception.organizationId() != null ? exception.organizationId() : "",
                        "siteId", exception.siteId() != null ? exception.siteId() : ""
                ))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleVehicleAccessDenied(
            GraphqlErrorBuilder<?> errorBuilder,
            VehicleAccessDeniedException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.FORBIDDEN)
                .message(exception.getMessage())
                .extensions(Map.of("code", "VEHICLE_ACCESS_DENIED"))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleAccessDenied(
            GraphqlErrorBuilder<?> errorBuilder,
            TenantAccessDeniedException exception
    ) {
        AuthenticatedUser actor = SecurityContext.get();
        AdministrativeAuditService audits = auditService.getIfAvailable();
        if (audits != null) {
            audits.recordDeniedEvent(
                    exception.eventType(),
                    actor != null ? actor.userId() : null,
                    "USER",
                    exception.organizationId() != null
                            ? exception.organizationId()
                            : actor != null ? actor.activeOrganizationId() : null,
                    exception.resourceType(),
                    exception.resourceId(),
                    exception.action(),
                    exception.getMessage(),
                    null
            );
        }
        return errorBuilder
                .errorType(ErrorType.FORBIDDEN)
                .message(exception.getMessage())
                .build();
    }
}
