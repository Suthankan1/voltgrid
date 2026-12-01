package com.voltgrid.operations.application.complaint;

public interface ComplaintMessagingPort {
    void enqueueCustomerUpdate(String organizationId, String referenceCode, String locale, String body);
}
