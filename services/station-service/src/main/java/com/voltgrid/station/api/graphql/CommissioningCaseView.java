package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.host.CommissioningCase;

import java.util.List;

/**
 * HOST-02 GraphQL view. {@code commercialActivationWired} stays false.
 */
public record CommissioningCaseView(
        String id,
        String organizationId,
        String siteId,
        String caseKey,
        int version,
        String status,
        Double capacityKw,
        String checklistVersion,
        String technicianUserId,
        String reviewerUserId,
        String rejectionReason,
        String submittedAt,
        String reviewedAt,
        String expiresAt,
        String createdAt,
        String updatedAt,
        List<CommissioningEvidenceView> evidence,
        boolean commercialActivationWired
) {
    public static CommissioningCaseView from(CommissioningCase commissioningCase) {
        return new CommissioningCaseView(
                commissioningCase.id(),
                commissioningCase.organizationId(),
                commissioningCase.siteId(),
                commissioningCase.caseKey(),
                commissioningCase.version(),
                commissioningCase.status().name(),
                commissioningCase.capacityKw() != null ? commissioningCase.capacityKw().doubleValue() : null,
                commissioningCase.checklistVersion(),
                commissioningCase.technicianUserId(),
                commissioningCase.reviewerUserId(),
                commissioningCase.rejectionReason(),
                commissioningCase.submittedAt() != null ? commissioningCase.submittedAt().toString() : null,
                commissioningCase.reviewedAt() != null ? commissioningCase.reviewedAt().toString() : null,
                commissioningCase.expiresAt() != null ? commissioningCase.expiresAt().toString() : null,
                commissioningCase.createdAt().toString(),
                commissioningCase.updatedAt().toString(),
                commissioningCase.evidence().stream().map(CommissioningEvidenceView::from).toList(),
                false
        );
    }
}
