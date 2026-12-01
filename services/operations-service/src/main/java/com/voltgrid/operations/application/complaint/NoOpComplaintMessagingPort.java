package com.voltgrid.operations.application.complaint;

import org.springframework.stereotype.Component;

@Component
public class NoOpComplaintMessagingPort implements ComplaintMessagingPort {

    @Override
    public void enqueueCustomerUpdate(String organizationId, String referenceCode, String locale, String body) {
        // Paid messaging remains disabled until OPS-03 provider approval.
    }
}
