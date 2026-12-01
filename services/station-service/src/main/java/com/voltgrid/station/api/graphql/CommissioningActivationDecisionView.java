package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.host.CommissioningActivationDecision;

/**
 * HOST-02 activation gate projection. CommercialActivationGate stays unwired.
 */
public record CommissioningActivationDecisionView(
        boolean allowed,
        String reasonCode,
        String detail,
        boolean commercialActivationWired
) {
    public static CommissioningActivationDecisionView from(CommissioningActivationDecision decision) {
        return new CommissioningActivationDecisionView(
                decision.allowed(),
                decision.reasonCode(),
                decision.detail(),
                false
        );
    }
}
