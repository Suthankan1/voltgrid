package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.compliance.LegalSourceRegistry;
import com.voltgrid.station.infrastructure.persistence.jpa.ComplianceAuthorityRecordEntity;

public record ComplianceAuthorityRecordView(
        String id,
        String organizationId,
        String siteId,
        String stationId,
        String authorityType,
        String issuer,
        String evidenceReference,
        String legalSourceId,
        boolean legalSourceCounselVerified,
        String effectiveFrom,
        String expiresAt,
        String reviewStatus,
        String reviewerId,
        int version,
        String supersedesId,
        String createdAt
) {
    public static ComplianceAuthorityRecordView from(
            ComplianceAuthorityRecordEntity entity,
            LegalSourceRegistry legalSourceRegistry
    ) {
        return new ComplianceAuthorityRecordView(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getSiteId(),
                entity.getStationId(),
                entity.getAuthorityType(),
                entity.getIssuer(),
                entity.getEvidenceReference(),
                entity.getLegalSourceId(),
                legalSourceRegistry.isCounselVerified(entity.getLegalSourceId()),
                entity.getEffectiveFrom() == null ? null : entity.getEffectiveFrom().toString(),
                entity.getExpiresAt() == null ? null : entity.getExpiresAt().toString(),
                entity.getReviewStatus(),
                entity.getReviewerId(),
                entity.getVersion(),
                entity.getSupersedesId(),
                entity.getCreatedAt() == null ? null : entity.getCreatedAt().toString()
        );
    }
}
