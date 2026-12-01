package com.voltgrid.operations.application.complaint;

import com.voltgrid.operations.domain.complaint.ComplaintAttachmentDescriptor;
import com.voltgrid.operations.domain.complaint.ComplaintCategory;

import java.util.List;

public record ComplaintIntakeRequest(
        String organizationId,
        String ownerSubjectId,
        String idempotencyKey,
        ComplaintCategory category,
        String subject,
        String details,
        String stationId,
        String transactionId,
        String receiptReference,
        String locale,
        boolean interruptedCharging,
        List<ComplaintAttachmentDescriptor> attachments
) {
}
