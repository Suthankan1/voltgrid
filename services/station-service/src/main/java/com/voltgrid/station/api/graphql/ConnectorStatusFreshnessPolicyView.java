package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.freshness.ConnectorStatusFreshnessEvaluator;

public record ConnectorStatusFreshnessPolicyView(
        int staleAfterSeconds,
        int maxFutureSkewSeconds,
        boolean commercialActivationWired,
        boolean staleCountsAsAvailable
) {
    public static ConnectorStatusFreshnessPolicyView from(
            ConnectorStatusFreshnessEvaluator evaluator,
            long maxFutureSkewSeconds
    ) {
        return new ConnectorStatusFreshnessPolicyView(
                Math.toIntExact(evaluator.staleAfter().toSeconds()),
                Math.toIntExact(maxFutureSkewSeconds),
                false,
                false
        );
    }
}
