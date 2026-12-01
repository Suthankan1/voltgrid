package com.voltgrid.operations.api.graphql;

import java.util.List;

public record IntakeComplaintInput(
        String organizationId,
        String idempotencyKey,
        String category,
        String subject,
        String details,
        String stationId,
        String transactionId,
        String receiptReference,
        String locale,
        Boolean interruptedCharging,
        List<ComplaintAttachmentInput> attachments
) {
}
