package com.voltgrid.station.domain.host;

import java.time.Instant;
import java.util.Objects;

public record CommissioningEvidence(
        String id,
        String caseId,
        CommissioningEvidenceType evidenceType,
        String referenceUri,
        String contentSha256,
        String recordedBy,
        Instant recordedAt
) {
    public CommissioningEvidence {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(caseId, "caseId");
        Objects.requireNonNull(evidenceType, "evidenceType");
        Objects.requireNonNull(referenceUri, "referenceUri");
        Objects.requireNonNull(recordedBy, "recordedBy");
        Objects.requireNonNull(recordedAt, "recordedAt");
        if (referenceUri.isBlank()) {
            throw new IllegalArgumentException("referenceUri must not be blank");
        }
        if (recordedBy.isBlank()) {
            throw new IllegalArgumentException("recordedBy must not be blank");
        }
    }
}
