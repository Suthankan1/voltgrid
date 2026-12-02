package com.voltgrid.station.api.graphql;

public record RemoteCommandCapabilityEvaluationView(
        boolean allowed,
        String reasonCode,
        String detail,
        boolean commercialActivationWired
) {
}
