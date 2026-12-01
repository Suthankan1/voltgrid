package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.ticket.OperationalTicketIntakeService;

/**
 * OPS-02 gate status. Partner bridge and observability auto-intake stay disabled.
 */
public record OperationalTicketPartnerModeView(
        String partnerIntegrationMode,
        boolean partnerBridgeEnabled,
        boolean observabilityAutoIntakeEnabled
) {
    public static OperationalTicketPartnerModeView current() {
        return new OperationalTicketPartnerModeView(
                OperationalTicketIntakeService.PARTNER_INTEGRATION_MODE.name(),
                false,
                false
        );
    }
}
