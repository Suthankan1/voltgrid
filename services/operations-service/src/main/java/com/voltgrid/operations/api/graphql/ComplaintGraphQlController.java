package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.BearerTokenContext;
import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.complaint.ComplaintIntakeRequest;
import com.voltgrid.operations.application.complaint.ComplaintIntakeService;
import com.voltgrid.operations.application.complaint.ComplaintSlaPolicyService;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.application.ticket.TicketAccessDeniedException;
import com.voltgrid.operations.domain.complaint.ComplaintAttachmentDescriptor;
import com.voltgrid.operations.domain.complaint.ComplaintCategory;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * ADM-03 complaint/support GraphQL surface.
 * Messaging and counsel-approved SLA calendars stay DISABLED.
 */
@Controller
public class ComplaintGraphQlController {

    private final ComplaintIntakeService intakeService;
    private final ComplaintSlaPolicyService slaPolicyService;
    private final DeniedAuditClient deniedAuditClient;

    @Value("${voltgrid.security.require-auth:true}")
    private boolean requireAuth = true;

    public ComplaintGraphQlController(
            ComplaintIntakeService intakeService,
            ComplaintSlaPolicyService slaPolicyService,
            DeniedAuditClient deniedAuditClient
    ) {
        this.intakeService = intakeService;
        this.slaPolicyService = slaPolicyService;
        this.deniedAuditClient = deniedAuditClient;
    }

    @QueryMapping
    public ComplaintSupportStatusView complaintSupportStatus(@Argument String organizationId) {
        authorizedOrganization(organizationId, OperationsPermission.COMPLAINT_SUPPORT);
        return ComplaintSupportStatusView.current(slaPolicyService);
    }

    @MutationMapping
    public ComplaintIntakeResultView intakeComplaint(@Argument IntakeComplaintInput input) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.COMPLAINT_SUPPORT);
        String actorId = requireActorSubjectId(org);
        return ComplaintIntakeResultView.from(intakeService.intake(new ComplaintIntakeRequest(
                org,
                actorId,
                input.idempotencyKey(),
                parseCategory(input.category()),
                input.subject(),
                input.details(),
                input.stationId(),
                input.transactionId(),
                input.receiptReference(),
                input.locale(),
                Boolean.TRUE.equals(input.interruptedCharging()),
                mapAttachments(input.attachments())
        )));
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
                    "ADM03_COMPLAINT",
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
                throw new TicketAccessDeniedException("Authenticated actor required for complaint intake");
            }
            return "SYSTEM";
        }
        return user.userId();
    }

    private static ComplaintCategory parseCategory(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("category is required");
        }
        try {
            return ComplaintCategory.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported complaint category: " + raw);
        }
    }

    private static List<ComplaintAttachmentDescriptor> mapAttachments(List<ComplaintAttachmentInput> inputs) {
        if (inputs == null || inputs.isEmpty()) {
            return List.of();
        }
        return inputs.stream()
                .map(input -> new ComplaintAttachmentDescriptor(
                        input.fileName(),
                        input.contentType(),
                        input.sizeBytes() == null ? 0L : input.sizeBytes().longValue()
                ))
                .toList();
    }
}
