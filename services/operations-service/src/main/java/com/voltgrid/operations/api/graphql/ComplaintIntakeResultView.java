package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.complaint.ComplaintIntakeResult;

public record ComplaintIntakeResultView(
        String ticketId,
        String referenceCode,
        String status,
        boolean slaTimersEnabled,
        boolean messagingEnabled
) {
    public static ComplaintIntakeResultView from(ComplaintIntakeResult result) {
        return new ComplaintIntakeResultView(
                result.ticketId(),
                result.referenceCode(),
                result.status().name(),
                result.slaTimersEnabled(),
                result.messagingEnabled()
        );
    }
}
