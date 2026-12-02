package com.voltgrid.station.application;

/** INT-04 Plug & Charge activation gate mirrored from Authorization Service. */
public record PlugAndChargeStatusView(
        String activationMode,
        boolean productionActivationAllowed,
        boolean productionCertificateIssuanceAllowed,
        boolean liveSessionAuthorizationAllowed,
        boolean sandboxRegistrationAllowed
) {
}
