package com.voltgrid.operations.application.complaint;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("notification-sandbox & !prod & !production")
public class NoOpComplaintMessagingPort implements ComplaintMessagingPort {

    @Override
    public void enqueueCustomerUpdate(String organizationId, String referenceCode, String locale, String body) {
        // Paid messaging remains disabled until OPS-03 provider approval.
    }
}
