package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.settlement.SettlementExportJob;

public record SettlementExportJobView(
        String id,
        String organizationId,
        String snapshotId,
        String format,
        String status,
        int rowCount,
        String contentSha256,
        String csvBody,
        String createdBy,
        String createdAt
) {
    public static SettlementExportJobView from(SettlementExportJob job) {
        return new SettlementExportJobView(
                job.id(),
                job.organizationId(),
                job.snapshotId(),
                job.format(),
                job.status(),
                job.rowCount(),
                job.contentSha256(),
                job.csvBody(),
                job.createdBy(),
                job.createdAt().toString()
        );
    }
}
