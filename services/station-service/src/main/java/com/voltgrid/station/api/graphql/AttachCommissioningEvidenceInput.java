package com.voltgrid.station.api.graphql;

public record AttachCommissioningEvidenceInput(
        String organizationId,
        String caseId,
        String evidenceType,
        String referenceUri,
        String contentSha256
) {
}
