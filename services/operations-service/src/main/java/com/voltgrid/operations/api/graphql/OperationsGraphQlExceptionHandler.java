package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.InvalidStationStatusPageSizeException;
import com.voltgrid.operations.application.ticket.InvalidTicketTransitionException;
import com.voltgrid.operations.application.ticket.TicketAccessDeniedException;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.web.bind.annotation.ControllerAdvice;

import java.util.Map;

@ControllerAdvice
public class OperationsGraphQlExceptionHandler {

    @GraphQlExceptionHandler
    public GraphQLError handlePermissionDenied(GraphqlErrorBuilder<?> errorBuilder, OperationsPermission.Denied exception) {
        return errorBuilder
                .errorType(ErrorType.FORBIDDEN)
                .message(exception.getMessage())
                .extensions(Map.of("code", "OPERATIONS_PERMISSION_DENIED"))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleInvalidStationStatusPageSize(
            GraphqlErrorBuilder<?> errorBuilder,
            InvalidStationStatusPageSizeException exception
    ) {
        return errorBuilder
                .errorType(
                        ErrorType.BAD_REQUEST
                )
                .message(
                        exception.getMessage()
                )
                .extensions(
                        Map.of(
                                "code",
                                "INVALID_PAGE_SIZE"
                        )
                )
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleInvalidTicketTransition(
            GraphqlErrorBuilder<?> errorBuilder,
            InvalidTicketTransitionException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.BAD_REQUEST)
                .message(exception.getMessage())
                .extensions(Map.of("code", "INVALID_TICKET_TRANSITION"))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleTicketAccessDenied(
            GraphqlErrorBuilder<?> errorBuilder,
            TicketAccessDeniedException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.FORBIDDEN)
                .message(exception.getMessage())
                .extensions(Map.of("code", "TICKET_ACCESS_DENIED"))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleTicketCursorUnconfigured(GraphqlErrorBuilder<?> errorBuilder,
                                                        OperationalTicketCursor.Unconfigured exception) {
        return errorBuilder.errorType(ErrorType.INTERNAL_ERROR)
                .message("Ticket pagination requires a configured Operations cursor signing key")
                .extensions(Map.of("code", "TICKET_CURSOR_UNCONFIGURED"))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleIllegalArgument(
            GraphqlErrorBuilder<?> errorBuilder,
            IllegalArgumentException exception
    ) {
        return errorBuilder
                .errorType(ErrorType.BAD_REQUEST)
                .message(exception.getMessage())
                .extensions(Map.of("code", "BAD_REQUEST"))
                .build();
    }
}
