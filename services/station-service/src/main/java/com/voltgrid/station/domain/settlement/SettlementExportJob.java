package com.voltgrid.station.domain.settlement;

import java.time.Instant;
import java.util.Objects;

public record SettlementExportJob(
        String id,
        String organizationId,
        String snapshotId,
        String format,
        String status,
        int rowCount,
        String contentSha256,
        String csvBody,
        String createdBy,
        Instant createdAt
) {
    public SettlementExportJob {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(snapshotId, "snapshotId");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(csvBody, "csvBody");
        Objects.requireNonNull(createdBy, "createdBy");
        Objects.requireNonNull(createdAt, "createdAt");
        if (rowCount < 0) {
            throw new IllegalArgumentException("rowCount must be >= 0");
        }
    }
}
