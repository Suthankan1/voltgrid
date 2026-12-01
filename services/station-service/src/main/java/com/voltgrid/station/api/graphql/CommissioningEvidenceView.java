package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.host.CommissioningEvidence;

public record CommissioningEvidenceView(
        String id,
        String caseId,
        String evidenceType,
        String referenceUri,
        String contentSha256,
        String recordedBy,
        String recordedAt
) {
    public static CommissioningEvidenceView from(CommissioningEvidence evidence) {
        return new CommissioningEvidenceView(
                evidence.id(),
                evidence.caseId(),
                evidence.evidenceType().name(),
                evidence.referenceUri(),
                evidence.contentSha256(),
                evidence.recordedBy(),
                evidence.recordedAt().toString()
        );
    }
}
