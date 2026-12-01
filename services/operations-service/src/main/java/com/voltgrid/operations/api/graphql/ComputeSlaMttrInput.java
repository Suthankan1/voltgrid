package com.voltgrid.operations.api.graphql;

public record ComputeSlaMttrInput(
        String organizationId,
        String windowId,
        Double totalRepairSeconds,
        Double outageCount,
        String provenance
) {
}
