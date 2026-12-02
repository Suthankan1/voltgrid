package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.partner.PartnerApiReadinessService;
import com.voltgrid.station.domain.partner.PartnerApiActivationMode;

import java.util.List;

public record PartnerApiStatusView(
        String activationMode,
        boolean livePartnerTrafficAllowed,
        boolean sandboxRegistrationAllowed,
        int maxQuotaPerMinute,
        List<String> allowedScopes,
        List<String> allowedEvents
) {
    public static PartnerApiStatusView current() {
        PartnerApiActivationMode mode = PartnerApiReadinessService.ACTIVATION_MODE;
        return new PartnerApiStatusView(
                mode.name(),
                mode != PartnerApiActivationMode.DISABLED,
                true,
                PartnerApiReadinessService.MAX_QUOTA_PER_MINUTE,
                List.copyOf(PartnerApiReadinessService.ALLOWED_SCOPES),
                List.copyOf(PartnerApiReadinessService.ALLOWED_EVENTS)
        );
    }
}
