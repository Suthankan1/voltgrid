package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.BearerTokenContext;
import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.OperationsCollectionBounds;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.application.ticket.OperationalTicketIntakeRequest;
import com.voltgrid.operations.application.ticket.OperationalTicketIntakeService;
import com.voltgrid.operations.application.ticket.OperationalTicketStore;
import com.voltgrid.operations.application.ticket.OperationalTicketTransitionService;
import com.voltgrid.operations.application.ticket.TicketAccessDeniedException;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import com.voltgrid.operations.domain.ticket.OperationalTicketSeverity;
import com.voltgrid.operations.domain.ticket.OperationalTicketSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * OPS-02 operational ticket GraphQL triage surface.
 * PartnerIntegrationMode stays DISABLED; observability auto-intake remains rejected.
 */
@Controller
public class OperationalTicketGraphQlController {

    private final OperationalTicketIntakeService intakeService;
    private final OperationalTicketTransitionService transitionService;
    private final OperationalTicketStore ticketStore;
    private final DeniedAuditClient deniedAuditClient;
    private final OperationalTicketCursor cursors;

    @Value("${voltgrid.security.require-auth:true}")
    private boolean requireAuth = true;

    public OperationalTicketGraphQlController(
            OperationalTicketIntakeService intakeService,
            OperationalTicketTransitionService transitionService,
            OperationalTicketStore ticketStore,
            DeniedAuditClient deniedAuditClient,
            @Value("${voltgrid.operations.ticket-cursor-key:}") String cursorKey
    ) {
        this.intakeService = intakeService;
        this.transitionService = transitionService;
        this.ticketStore = ticketStore;
        this.deniedAuditClient = deniedAuditClient;
        this.cursors = new OperationalTicketCursor(cursorKey);
    }

    @QueryMapping
    public OperationalTicketPartnerModeView operationalTicketPartnerMode(
            @Argument String organizationId
    ) {
        authorizedOrganization(organizationId, OperationsPermission.TICKET_READ);
        return OperationalTicketPartnerModeView.current();
    }

    @QueryMapping
    public List<OperationalTicketView> operationalTickets(@Argument String organizationId) {
        String org = authorizedOrganization(organizationId, OperationsPermission.TICKET_READ);
        return ticketStore.listByOrganization(org).stream()
                .map(OperationalTicketView::from)
                .toList();
    }

    public record PageInfo(boolean hasNextPage, String endCursor) {}
    public record TicketPage(List<OperationalTicketView> nodes, PageInfo pageInfo) {}

    @QueryMapping
    public TicketPage operationalTicketConnection(@Argument String organizationId, @Argument int first,
                                                  @Argument String after) {
        String org = authorizedOrganization(organizationId, OperationsPermission.TICKET_READ);
        if (first < 1 || first > OperationsCollectionBounds.MAX_LIST_ROWS) {
            throw new IllegalArgumentException("Ticket page size must be between 1 and "
                    + OperationsCollectionBounds.MAX_LIST_ROWS);
        }
        var position = cursors.decode(org, after);
        var rows = ticketStore.listPage(org, position, first + 1);
        boolean hasNext = rows.size() > first;
        var page = hasNext ? rows.subList(0, first) : rows;
        String endCursor = null;
        if (!page.isEmpty()) {
            var last = page.getLast();
            endCursor = cursors.encode(org, new OperationalTicketStore.Position(last.updatedAt(), last.id()));
        }
        return new TicketPage(page.stream().map(OperationalTicketView::from).toList(),
                new PageInfo(hasNext, endCursor));
    }

    @QueryMapping
    public OperationalTicketView operationalTicket(
            @Argument String ticketId,
            @Argument String organizationId
    ) {
        String org = authorizedOrganization(organizationId, OperationsPermission.TICKET_READ);
        return OperationalTicketView.from(intakeService.requireOwned(org, ticketId, org));
    }

    @MutationMapping
    public OperationalTicketView intakeOperationalTicket(
            @Argument IntakeOperationalTicketInput input
    ) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.TICKET_MANAGE);
        String actorId = requireActorSubjectId(org);
        OperationalTicketSource source = parseSource(input.source());
        OperationalTicketSeverity severity = parseSeverity(input.severity());
        boolean inferOffline = Boolean.TRUE.equals(input.inferFaultFromOfflineOnly());

        return OperationalTicketView.from(intakeService.intake(new OperationalTicketIntakeRequest(
                org,
                source,
                severity,
                input.stationId(),
                input.transactionId(),
                input.connectorKey(),
                input.subject(),
                input.details(),
                actorId,
                input.idempotencyKey(),
                inferOffline
        )));
    }

    @MutationMapping
    public OperationalTicketView assignOperationalTicket(
            @Argument TransitionOperationalTicketInput input
    ) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.TICKET_MANAGE);
        String actorId = requireActorSubjectId(org);
        long expectedVersion = requireExpectedVersion(input.expectedVersion());
        return OperationalTicketView.from(transitionService.assign(
                org,
                input.ticketId(),
                actorId,
                input.assigneeSubjectId(),
                input.note(),
                expectedVersion
        ));
    }

    @MutationMapping
    public OperationalTicketView resolveOperationalTicket(
            @Argument TransitionOperationalTicketInput input
    ) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.TICKET_MANAGE);
        String actorId = requireActorSubjectId(org);
        long expectedVersion = requireExpectedVersion(input.expectedVersion());
        return OperationalTicketView.from(transitionService.resolve(
                org,
                input.ticketId(),
                actorId,
                input.note(),
                expectedVersion
        ));
    }

    @MutationMapping
    public OperationalTicketView closeOperationalTicket(
            @Argument TransitionOperationalTicketInput input
    ) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.TICKET_MANAGE);
        String actorId = requireActorSubjectId(org);
        long expectedVersion = requireExpectedVersion(input.expectedVersion());
        return OperationalTicketView.from(transitionService.close(
                org,
                input.ticketId(),
                actorId,
                input.note(),
                expectedVersion
        ));
    }

    @MutationMapping
    public OperationalTicketView reopenOperationalTicket(
            @Argument TransitionOperationalTicketInput input
    ) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.TICKET_MANAGE);
        String actorId = requireActorSubjectId(org);
        long expectedVersion = requireExpectedVersion(input.expectedVersion());
        return OperationalTicketView.from(transitionService.reopen(
                org,
                input.ticketId(),
                actorId,
                input.note(),
                expectedVersion
        ));
    }

    private String authorizedOrganization(String requestedOrganizationId, OperationsPermission permission) {
        AuthenticatedUser user = SecurityContext.get();
        if (user == null) {
            if (requireAuth) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Organization access denied");
            }
            if (requestedOrganizationId == null || requestedOrganizationId.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "organizationId required");
            }
            return requestedOrganizationId;
        }
        if (requestedOrganizationId != null && !requestedOrganizationId.isBlank()
                && !requestedOrganizationId.equals(user.activeOrganizationId())) {
            deniedAuditClient.recordTenantDenial(
                    BearerTokenContext.get(),
                    requestedOrganizationId,
                    "OPS02_TICKET",
                    "Requested organization does not match active tenant context"
            );
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Organization access denied");
        }
        if (user.activeOrganizationId() == null || user.activeOrganizationId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Organization access denied");
        }
        permission.require(user, deniedAuditClient);
        return user.activeOrganizationId();
    }

    private String requireActorSubjectId(String organizationId) {
        AuthenticatedUser user = SecurityContext.get();
        if (user == null || user.userId() == null || user.userId().isBlank()) {
            if (requireAuth) {
                throw new TicketAccessDeniedException("Authenticated operator required for ticket mutation");
            }
            return "SYSTEM";
        }
        return user.userId();
    }

    private static long requireExpectedVersion(Integer expectedVersion) {
        if (expectedVersion == null || expectedVersion < 0) {
            throw new IllegalArgumentException("expectedVersion must be a non-negative integer");
        }
        return expectedVersion.longValue();
    }

    private static OperationalTicketSource parseSource(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("source is required");
        }
        try {
            return OperationalTicketSource.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported ticket source: " + raw);
        }
    }

    private static OperationalTicketSeverity parseSeverity(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("severity is required");
        }
        try {
            return OperationalTicketSeverity.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported ticket severity: " + raw);
        }
    }
}
