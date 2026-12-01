package com.voltgrid.station.domain.host;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record CommissioningCase(
        String id,
        String organizationId,
        String siteId,
        String caseKey,
        int version,
        CommissioningCaseStatus status,
        BigDecimal capacityKw,
        String checklistVersion,
        String technicianUserId,
        String reviewerUserId,
        String rejectionReason,
        Instant submittedAt,
        Instant reviewedAt,
        Instant expiresAt,
        Instant createdAt,
        Instant updatedAt,
        List<CommissioningEvidence> evidence
) {
    public CommissioningCase {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(caseKey, "caseKey");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(checklistVersion, "checklistVersion");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
        evidence = evidence == null ? List.of() : List.copyOf(evidence);
    }

    public CommissioningCase withEvidence(List<CommissioningEvidence> nextEvidence) {
        return new CommissioningCase(
                id, organizationId, siteId, caseKey, version, status, capacityKw, checklistVersion,
                technicianUserId, reviewerUserId, rejectionReason, submittedAt, reviewedAt, expiresAt,
                createdAt, updatedAt, nextEvidence
        );
    }
}
