package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.compliance.CommercialActivationDecision;

public record CommercialActivationEvaluationView(
        boolean allowed,
        String reasonCode,
        String detail
) {
    public static CommercialActivationEvaluationView from(CommercialActivationDecision decision) {
        return new CommercialActivationEvaluationView(
                decision.allowed(),
                decision.reasonCode(),
                decision.detail()
        );
    }
}
