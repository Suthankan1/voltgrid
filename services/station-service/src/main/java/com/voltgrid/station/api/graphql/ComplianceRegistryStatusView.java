package com.voltgrid.station.api.graphql;

/**
 * ADM-01 registry gate summary. Counsel verification stays UNVERIFIED by default.
 */
public record ComplianceRegistryStatusView(
        String counselVerificationMode,
        boolean counselVerifiedSourcesPresent,
        boolean commercialActivationAllowedByDefault,
        boolean registryReadsAllowed
) {
    public static ComplianceRegistryStatusView current() {
        return new ComplianceRegistryStatusView(
                "UNVERIFIED_BY_DEFAULT",
                false,
                false,
                true
        );
    }
}
