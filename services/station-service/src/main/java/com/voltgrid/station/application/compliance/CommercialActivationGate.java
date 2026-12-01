package com.voltgrid.station.application.compliance;

import com.voltgrid.station.domain.compliance.CommercialActivationDecision;
import com.voltgrid.station.domain.compliance.ComplianceAuthorityType;
import com.voltgrid.station.domain.compliance.ComplianceReviewStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.ComplianceAuthorityRecordEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ComplianceAuthorityRecordJpaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Server-side commercial activation gate for ADM-01.
 * Unverified counsel sources and non-ACTIVE/expired authorities always deny.
 */
@Service
public class CommercialActivationGate {

    private final ComplianceAuthorityRecordJpaRepository records;
    private final LegalSourceRegistry legalSources;
    private final Clock clock;

    @Autowired
    public CommercialActivationGate(
            ComplianceAuthorityRecordJpaRepository records,
            LegalSourceRegistry legalSources
    ) {
        this(records, legalSources, Clock.systemUTC());
    }

    CommercialActivationGate(
            ComplianceAuthorityRecordJpaRepository records,
            LegalSourceRegistry legalSources,
            Clock clock
    ) {
        this.records = records;
        this.legalSources = legalSources;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public CommercialActivationDecision evaluateOrganization(String organizationId) {
        if (organizationId == null || organizationId.isBlank()) {
            return CommercialActivationDecision.deny("MISSING_ORGANIZATION", "organizationId is required");
        }

        List<ComplianceAuthorityRecordEntity> history =
                records.findByOrganizationIdOrderByTypeAndVersionDesc(organizationId);
        if (history.isEmpty()) {
            return CommercialActivationDecision.deny(
                    "NO_AUTHORITY_RECORD",
                    "No compliance authority records exist for organization " + organizationId
            );
        }

        Instant now = clock.instant();
        for (ComplianceAuthorityType required : EnumSet.of(
                ComplianceAuthorityType.CPO_AUTHORITY,
                ComplianceAuthorityType.EMSP_REGISTRATION
        )) {
            ComplianceAuthorityRecordEntity latest = latestForType(history, required);
            if (latest == null) {
                return CommercialActivationDecision.deny(
                        "MISSING_" + required.name(),
                        "No " + required.name() + " record for organization " + organizationId
                );
            }

            CommercialActivationDecision typeDecision = evaluateRecord(latest, now);
            if (!typeDecision.allowed()) {
                return typeDecision;
            }
        }

        return CommercialActivationDecision.allow(
                "Active CPO and EMSP authorities present for organization " + organizationId
        );
    }

    private CommercialActivationDecision evaluateRecord(ComplianceAuthorityRecordEntity record, Instant now) {
        if (!legalSources.isCounselVerified(record.getLegalSourceId())) {
            return CommercialActivationDecision.deny(
                    "LEGAL_SOURCE_UNVERIFIED",
                    "legal_source_id " + record.getLegalSourceId() + " is not counsel-verified"
            );
        }

        ComplianceReviewStatus status;
        try {
            status = ComplianceReviewStatus.valueOf(record.getReviewStatus());
        } catch (RuntimeException invalid) {
            return CommercialActivationDecision.deny(
                    "INVALID_REVIEW_STATUS",
                    "Unsupported review_status " + record.getReviewStatus()
            );
        }

        if (status != ComplianceReviewStatus.ACTIVE) {
            return CommercialActivationDecision.deny(
                    "AUTHORITY_" + status.name(),
                    "Latest " + record.getAuthorityType() + " is " + status.name()
            );
        }

        if (record.getEffectiveFrom() != null && record.getEffectiveFrom().isAfter(now)) {
            return CommercialActivationDecision.deny(
                    "AUTHORITY_NOT_YET_EFFECTIVE",
                    "Authority " + record.getId() + " is not effective yet"
            );
        }

        if (record.getExpiresAt() != null && !record.getExpiresAt().isAfter(now)) {
            return CommercialActivationDecision.deny(
                    "AUTHORITY_EXPIRED",
                    "Authority " + record.getId() + " expired at " + record.getExpiresAt()
            );
        }

        return CommercialActivationDecision.allow("Authority " + record.getId() + " is active");
    }

    private static ComplianceAuthorityRecordEntity latestForType(
            List<ComplianceAuthorityRecordEntity> history,
            ComplianceAuthorityType type
    ) {
        return history.stream()
                .filter(record -> type.name().equals(record.getAuthorityType()))
                .max(Comparator.comparingInt(ComplianceAuthorityRecordEntity::getVersion))
                .orElse(null);
    }
}
