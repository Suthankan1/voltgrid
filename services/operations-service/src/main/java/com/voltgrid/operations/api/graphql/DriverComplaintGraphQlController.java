package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.complaint.ComplaintIntakeRequest;
import com.voltgrid.operations.application.complaint.ComplaintIntakeService;
import com.voltgrid.operations.application.ticket.OperationalTicketStore;
import com.voltgrid.operations.domain.complaint.ComplaintCategory;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import com.voltgrid.operations.domain.ticket.OperationalTicket;
import com.voltgrid.operations.domain.ticket.OperationalTicketSource;
import com.voltgrid.operations.domain.ticket.OperationalTicketStatus;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Controller
public class DriverComplaintGraphQlController {
    private static final Set<String> LOCALES = Set.of("en", "si", "ta");
    private static final Pattern REFERENCE = Pattern.compile("VG-T-[A-Z0-9]{0,8}-[0-9]{6,19}");
    private final ComplaintIntakeService intake;
    private final OperationalTicketStore tickets;

    public DriverComplaintGraphQlController(ComplaintIntakeService intake, OperationalTicketStore tickets) {
        this.intake = intake;
        this.tickets = tickets;
    }

    @MutationMapping
    public DriverComplaintView driverIntakeComplaint(@Argument DriverIntakeComplaintInput input) {
        AuthenticatedUser user = requireDriver();
        String subject = requireText(input.subject(), 160, "Subject");
        String details = requireText(input.details(), 2000, "Details");
        if (!LOCALES.contains(input.locale())) {
            throw new IllegalArgumentException("Unsupported complaint language");
        }
        String key = scopedKey(user, input.idempotencyKey());
        try {
            var result = intake.intake(new ComplaintIntakeRequest(user.activeOrganizationId(), user.userId(),
                    key, input.category(), subject, details, null, null, null, input.locale(), false, List.of()));
            return ownComplaint(user, tickets.findById(user.activeOrganizationId(), result.ticketId()))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Complaint access denied"));
        } catch (IllegalStateException conflict) {
            if (!(conflict.getCause() instanceof DataIntegrityViolationException)) {
                throw conflict;
            }
            // The database arbitrates simultaneous submissions with the same key.
            return ownComplaint(user, tickets.findByIdempotencyKey(user.activeOrganizationId(), key))
                    .orElseThrow(() -> conflict);
        }
    }

    @QueryMapping
    public @Nullable DriverComplaintView driverComplaintStatus(@Argument String referenceCode) {
        AuthenticatedUser user = requireDriver();
        if (!REFERENCE.matcher(referenceCode).matches()) {
            throw new IllegalArgumentException("Invalid complaint reference");
        }
        return ownComplaint(user, tickets.findByReference(user.activeOrganizationId(), referenceCode)).orElse(null);
    }

    private static AuthenticatedUser requireDriver() {
        var user = SecurityContext.get();
        if (user == null || !StringUtils.hasText(user.userId()) || !StringUtils.hasText(user.activeOrganizationId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "An active organization session is required");
        }
        return user;
    }

    private static Optional<DriverComplaintView> ownComplaint(AuthenticatedUser user, Optional<OperationalTicket> ticket) {
        return ticket.filter(row -> user.activeOrganizationId().equals(row.organizationId())
                        && row.source() == OperationalTicketSource.CUSTOMER_COMPLAINT
                        && user.userId().equals(row.ownerSubjectId()))
                .map(row -> new DriverComplaintView(row.referenceCode(), row.status()));
    }

    private static String requireText(String input, int maxLength, String name) {
        String text = input.strip();
        if (text.isEmpty() || text.length() > maxLength) {
            throw new IllegalArgumentException(name + " is required and must be at most " + maxLength + " characters");
        }
        return text;
    }

    private static String scopedKey(AuthenticatedUser user, String clientKey) {
        if (clientKey.length() != 36) {
            throw new IllegalArgumentException("Invalid complaint submission identifier");
        }
        UUID id = UUID.fromString(clientKey);
        if (!id.toString().equalsIgnoreCase(clientKey)) {
            throw new IllegalArgumentException("Invalid complaint submission identifier");
        }
        String organization = user.activeOrganizationId();
        String subject = user.userId();
        String scope = organization.length() + ":" + organization + subject.length() + ":" + subject + id;
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(scope.getBytes(StandardCharsets.UTF_8));
            return "driver-complaint-" + HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 unavailable", impossible);
        }
    }

    record DriverIntakeComplaintInput(
            String idempotencyKey, ComplaintCategory category, String subject, String details, String locale
    ) {}

    record DriverComplaintView(String referenceCode, OperationalTicketStatus status) {}
}
