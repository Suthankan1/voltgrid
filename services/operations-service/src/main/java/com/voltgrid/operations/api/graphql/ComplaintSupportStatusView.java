package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.complaint.ComplaintIntakeService;
import com.voltgrid.operations.application.complaint.ComplaintSlaPolicyService;
import com.voltgrid.operations.domain.complaint.ComplaintMessagingMode;

public record ComplaintSupportStatusView(
        String partnerIntegrationMode,
        String messagingMode,
        boolean messagingEnabled,
        String slaPolicyMode,
        String slaVerificationStatus,
        boolean slaTimersEnabled
) {
    public static ComplaintSupportStatusView current(ComplaintSlaPolicyService slaPolicy) {
        return new ComplaintSupportStatusView(
                ComplaintIntakeService.PARTNER_INTEGRATION_MODE.name(),
                ComplaintIntakeService.MESSAGING_MODE.name(),
                ComplaintIntakeService.MESSAGING_MODE != ComplaintMessagingMode.DISABLED,
                slaPolicy.mode().name(),
                slaPolicy.verificationStatus().name(),
                slaPolicy.mayDisplaySlaTimers()
        );
    }
}
