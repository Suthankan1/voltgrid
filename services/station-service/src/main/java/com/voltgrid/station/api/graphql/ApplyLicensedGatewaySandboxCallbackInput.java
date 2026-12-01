package com.voltgrid.station.api.graphql;

public record ApplyLicensedGatewaySandboxCallbackInput(
        String organizationId,
        String intentId,
        String outcome,
        String reportedAmountLkr,
        String reportedCurrency,
        String signatureHex
) {
}
