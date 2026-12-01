package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.fraud.FraudRiskService;

public record FraudRiskStatusView(
        String adverseActionMode,
        boolean adverseActionAllowed,
        boolean manualReviewRequired
) {
    public static FraudRiskStatusView current() {
        return new FraudRiskStatusView(
                FraudRiskService.ADVERSE_ACTION_MODE.name(),
                false,
                true
        );
    }
}
