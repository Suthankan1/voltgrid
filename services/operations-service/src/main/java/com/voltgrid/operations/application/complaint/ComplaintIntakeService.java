package com.voltgrid.operations.application.complaint;

import com.voltgrid.operations.application.ticket.OperationalTicketIntakeRequest;
import com.voltgrid.operations.application.ticket.OperationalTicketIntakeService;
import com.voltgrid.operations.domain.complaint.ComplaintCategory;
import com.voltgrid.operations.domain.complaint.ComplaintMessagingMode;
import com.voltgrid.operations.domain.ticket.OperationalTicket;
import com.voltgrid.operations.domain.ticket.OperationalTicketSeverity;
import com.voltgrid.operations.domain.ticket.OperationalTicketSource;
import com.voltgrid.operations.domain.ticket.PartnerIntegrationMode;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Objects;

/**
 * ADM-03 complaint intake facade over OPS-02 tickets.
 * Reuses ticket references; does not invent SLA deadlines or send paid messages.
 */
@Service
public class ComplaintIntakeService {

    public static final PartnerIntegrationMode PARTNER_INTEGRATION_MODE = PartnerIntegrationMode.DISABLED;
    public static final ComplaintMessagingMode MESSAGING_MODE = ComplaintMessagingMode.DISABLED;

    private final OperationalTicketIntakeService ticketIntake;
    private final ComplaintAttachmentPolicy attachmentPolicy;
    private final ComplaintSlaPolicyService slaPolicy;
    private final @Nullable ComplaintMessagingPort messagingPort;

    public ComplaintIntakeService(
            OperationalTicketIntakeService ticketIntake,
            ComplaintAttachmentPolicy attachmentPolicy,
            ComplaintSlaPolicyService slaPolicy,
            @Nullable ComplaintMessagingPort messagingPort
    ) {
        this.ticketIntake = ticketIntake;
        this.attachmentPolicy = attachmentPolicy;
        this.slaPolicy = slaPolicy;
        this.messagingPort = messagingPort;
    }

    public ComplaintIntakeResult intake(ComplaintIntakeRequest request) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(request.category(), "category");
        attachmentPolicy.assertBatchAllowed(request.attachments());

        OperationalTicketSeverity severity = request.interruptedCharging()
                ? OperationalTicketSeverity.HIGH
                : OperationalTicketSeverity.MEDIUM;

        String details = composeDetails(request);
        OperationalTicket ticket = ticketIntake.intake(new OperationalTicketIntakeRequest(
                request.organizationId(),
                OperationalTicketSource.CUSTOMER_COMPLAINT,
                severity,
                request.stationId(),
                request.transactionId(),
                null,
                request.subject(),
                details,
                request.ownerSubjectId(),
                request.idempotencyKey(),
                false
        ));

        // Messaging stays disabled — never enqueue paid SMS/email/push here.
        if (messagingPort != null && MESSAGING_MODE != ComplaintMessagingMode.DISABLED) {
            messagingPort.enqueueCustomerUpdate(
                    ticket.organizationId(),
                    ticket.referenceCode(),
                    request.locale(),
                    "status=" + ticket.status()
            );
        }

        return new ComplaintIntakeResult(
                ticket.id(),
                ticket.referenceCode(),
                ticket.status(),
                slaPolicy.mayDisplaySlaTimers(),
                false
        );
    }

    public PartnerIntegrationMode partnerIntegrationMode() {
        return PARTNER_INTEGRATION_MODE;
    }

    private static String composeDetails(ComplaintIntakeRequest request) {
        StringBuilder builder = new StringBuilder();
        builder.append("category=").append(request.category().name());
        if (request.locale() != null && !request.locale().isBlank()) {
            builder.append("; locale=").append(request.locale().trim().toLowerCase(Locale.ROOT));
        }
        if (request.receiptReference() != null && !request.receiptReference().isBlank()) {
            builder.append("; receiptReference=").append(request.receiptReference().trim());
        }
        if (request.interruptedCharging()) {
            builder.append("; interruptedCharging=true");
        }
        if (request.details() != null && !request.details().isBlank()) {
            builder.append("; ").append(request.details().trim());
        }
        if (request.category() == ComplaintCategory.BILLING && request.receiptReference() == null) {
            builder.append("; billingWithoutReceipt=true");
        }
        return builder.toString();
    }
}
