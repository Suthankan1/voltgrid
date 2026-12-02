package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.PlugAndChargeStatusView;

public record PlugAndChargeStatusGraphqlView(
        String activationMode,
        boolean productionActivationAllowed,
        boolean productionCertificateIssuanceAllowed,
        boolean liveSessionAuthorizationAllowed,
        boolean sandboxRegistrationAllowed
) {
    public static PlugAndChargeStatusGraphqlView from(PlugAndChargeStatusView status) {
        return new PlugAndChargeStatusGraphqlView(
                status.activationMode(),
                status.productionActivationAllowed(),
                status.productionCertificateIssuanceAllowed(),
                status.liveSessionAuthorizationAllowed(),
                status.sandboxRegistrationAllowed()
        );
    }
}
