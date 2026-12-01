package com.voltgrid.operations.application.ticket;

import com.voltgrid.operations.domain.ticket.OperationalTicket;
import com.voltgrid.operations.domain.ticket.OperationalTicketSource;
import com.voltgrid.operations.domain.ticket.OperationalTicketStatus;
import com.voltgrid.operations.domain.ticket.OperationalTicketTransition;
import com.voltgrid.operations.domain.ticket.PartnerIntegrationMode;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * OPS-02 ticket intake foundation.
 * Rejects offline-only fault inference and keeps partner/OCPI bridges disabled.
 */
@Service
public class OperationalTicketIntakeService {

    public static final PartnerIntegrationMode PARTNER_INTEGRATION_MODE = PartnerIntegrationMode.DISABLED;

    private final OperationalTicketStore store;
    private final OperationalTicketNotificationPort notifications;
    private final Clock clock;
    private final AtomicLong referenceSequence = new AtomicLong(1);

    public OperationalTicketIntakeService(
            OperationalTicketStore store,
            OperationalTicketNotificationPort notifications,
            Clock clock
    ) {
        this.store = store;
        this.notifications = notifications;
        this.clock = clock;
    }

    public PartnerIntegrationMode partnerIntegrationMode() {
        return PARTNER_INTEGRATION_MODE;
    }

    public OperationalTicket intake(OperationalTicketIntakeRequest request) {
        Objects.requireNonNull(request, "request");
        requireNonBlank(request.organizationId(), "organizationId");
        requireNonBlank(request.ownerSubjectId(), "ownerSubjectId");
        requireNonBlank(request.idempotencyKey(), "idempotencyKey");
        requireNonBlank(request.subject(), "subject");
        Objects.requireNonNull(request.source(), "source");
        Objects.requireNonNull(request.severity(), "severity");

        if (request.inferFaultFromOfflineOnly()) {
            throw new InvalidTicketTransitionException(
                    "must not create tickets by inferring fault solely from offline status"
            );
        }
        if (request.source() == OperationalTicketSource.OBSERVABILITY_ALERT) {
            throw new InvalidTicketTransitionException(
                    "observability auto-intake remains disabled in this foundation"
            );
        }

        Optional<OperationalTicket> existing = store.findByIdempotencyKey(
                request.organizationId(), request.idempotencyKey()
        );
        if (existing.isPresent()) {
            return existing.get();
        }

        Instant now = clock.instant();
        String id = "tkt_" + UUID.randomUUID().toString().replace("-", "");
        String reference = nextReference(request.organizationId());
        OperationalTicket ticket = new OperationalTicket(
                id,
                request.organizationId(),
                reference,
                request.source(),
                request.severity(),
                OperationalTicketStatus.OPEN,
                blankToNull(request.stationId()),
                blankToNull(request.transactionId()),
                blankToNull(request.connectorKey()),
                request.subject().trim(),
                request.details(),
                request.ownerSubjectId().trim(),
                null,
                request.idempotencyKey().trim(),
                0L,
                now,
                now,
                null,
                null
        );
        OperationalTicketTransition created = new OperationalTicketTransition(
                "trn_" + UUID.randomUUID().toString().replace("-", ""),
                ticket.id(),
                ticket.organizationId(),
                null,
                OperationalTicketStatus.OPEN,
                ticket.ownerSubjectId(),
                "intake",
                now
        );
        store.saveNew(ticket, created);
        notifications.onTicketCreated(ticket);
        return ticket;
    }

    public OperationalTicket requireOwned(String organizationId, String ticketId, String requesterOrgId) {
        if (isBlank(organizationId) || isBlank(requesterOrgId) || !organizationId.equals(requesterOrgId)) {
            throw new TicketAccessDeniedException("cross-tenant ticket access denied");
        }
        return store.findById(organizationId, ticketId)
                .orElseThrow(() -> new TicketAccessDeniedException("ticket not found for tenant"));
    }

    private String nextReference(String organizationId) {
        long seq = referenceSequence.getAndIncrement();
        String org = organizationId.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        if (org.length() > 8) {
            org = org.substring(0, 8);
        }
        return "VG-T-" + org + "-" + String.format(Locale.ROOT, "%06d", seq);
    }

    private static void requireNonBlank(String value, String name) {
        if (isBlank(value)) {
            throw new IllegalArgumentException(name + " is required");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }
}
