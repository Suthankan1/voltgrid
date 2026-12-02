package com.voltgrid.station.api.graphql;

public record PrivacyRetentionStatusView(
        String counselVerificationMode,
        boolean destructivePersonalDataPurgeAllowed,
        boolean dryRunAllowed,
        boolean inventoryDocumented
) {
    public static PrivacyRetentionStatusView current() {
        return new PrivacyRetentionStatusView(
                "UNVERIFIED_BY_COUNSEL",
                false,
                true,
                true
        );
    }
}
