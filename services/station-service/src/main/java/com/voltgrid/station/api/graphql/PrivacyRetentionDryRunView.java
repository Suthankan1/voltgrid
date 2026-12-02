package com.voltgrid.station.api.graphql;

public record PrivacyRetentionDryRunView(
        String organizationId,
        String dataset,
        int retentionWindowHours,
        long candidateCount,
        boolean rowsDeleted,
        String note
) {
}
