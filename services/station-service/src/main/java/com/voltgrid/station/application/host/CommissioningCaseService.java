package com.voltgrid.station.application.host;

import com.voltgrid.station.domain.host.CommissioningCase;
import com.voltgrid.station.domain.host.CommissioningCaseStatus;
import com.voltgrid.station.domain.host.CommissioningEvidence;
import com.voltgrid.station.domain.host.CommissioningEvidenceType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * HOST-02 commissioning case lifecycle. Prior versions stay immutable; rejection requires a new version.
 */
@Service
public class CommissioningCaseService {

    public static final String DEFAULT_CHECKLIST_VERSION = "host-02-checklist-v1";
    public static final Set<CommissioningEvidenceType> REQUIRED_EVIDENCE = EnumSet.of(
            CommissioningEvidenceType.SITE_SURVEY,
            CommissioningEvidenceType.ELECTRICAL_APPROVAL,
            CommissioningEvidenceType.HARDWARE_CAPABILITY,
            CommissioningEvidenceType.METER_CALIBRATION,
            CommissioningEvidenceType.ACCEPTANCE_SIGN_OFF
    );

    private final CommissioningCaseStore store;
    private final Clock clock;

    public CommissioningCaseService(CommissioningCaseStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public CommissioningCase openDraft(
            String organizationId,
            String siteId,
            String caseKey,
            BigDecimal capacityKw,
            String technicianUserId
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(siteId, "siteId");
        requireNonBlank(caseKey, "caseKey");
        requireNonBlank(technicianUserId, "technicianUserId");

        int nextVersion = store.findLatest(organizationId, siteId, caseKey.trim())
                .map(c -> c.version() + 1)
                .orElse(1);
        Instant now = clock.instant();
        CommissioningCase draft = new CommissioningCase(
                "cc_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                siteId.trim(),
                caseKey.trim(),
                nextVersion,
                CommissioningCaseStatus.DRAFT,
                capacityKw,
                DEFAULT_CHECKLIST_VERSION,
                technicianUserId.trim(),
                null,
                null,
                null,
                null,
                null,
                now,
                now,
                List.of()
        );
        return store.saveCase(draft);
    }

    public CommissioningEvidence attachEvidence(
            String caseId,
            CommissioningEvidenceType type,
            String referenceUri,
            String contentSha256,
            String recordedBy
    ) {
        CommissioningCase current = requireCase(caseId);
        if (current.status() != CommissioningCaseStatus.DRAFT) {
            throw new InvalidCommissioningTransitionException(
                    "Evidence can only be attached to DRAFT cases"
            );
        }
        if (!Objects.equals(current.technicianUserId(), recordedBy)) {
            throw new CommissioningAccessDeniedException(
                    "Only the assigned technician may attach evidence"
            );
        }
        Instant now = clock.instant();
        CommissioningEvidence evidence = new CommissioningEvidence(
                "cev_" + UUID.randomUUID().toString().replace("-", ""),
                current.id(),
                type,
                referenceUri.trim(),
                contentSha256,
                recordedBy.trim(),
                now
        );
        return store.saveEvidence(evidence);
    }

    public CommissioningCase submit(String caseId, String technicianUserId) {
        CommissioningCase current = requireCase(caseId);
        if (current.status() != CommissioningCaseStatus.DRAFT) {
            throw new InvalidCommissioningTransitionException("Only DRAFT cases can be submitted");
        }
        if (!Objects.equals(current.technicianUserId(), technicianUserId)) {
            throw new CommissioningAccessDeniedException("Only the assigned technician may submit");
        }
        Set<CommissioningEvidenceType> present = EnumSet.noneOf(CommissioningEvidenceType.class);
        for (CommissioningEvidence evidence : current.evidence()) {
            present.add(evidence.evidenceType());
        }
        if (!present.containsAll(REQUIRED_EVIDENCE)) {
            throw new InvalidCommissioningTransitionException(
                    "Missing required evidence: " + missing(present)
            );
        }
        Instant now = clock.instant();
        CommissioningCase submitted = new CommissioningCase(
                current.id(),
                current.organizationId(),
                current.siteId(),
                current.caseKey(),
                current.version(),
                CommissioningCaseStatus.SUBMITTED,
                current.capacityKw(),
                current.checklistVersion(),
                current.technicianUserId(),
                current.reviewerUserId(),
                null,
                now,
                null,
                current.expiresAt(),
                current.createdAt(),
                now,
                current.evidence()
        );
        return store.saveCase(submitted);
    }

    public CommissioningCase approve(String caseId, String reviewerUserId, Instant expiresAt) {
        CommissioningCase current = requireCase(caseId);
        if (current.status() != CommissioningCaseStatus.SUBMITTED) {
            throw new InvalidCommissioningTransitionException("Only SUBMITTED cases can be approved");
        }
        requireNonBlank(reviewerUserId, "reviewerUserId");
        if (Objects.equals(current.technicianUserId(), reviewerUserId)) {
            throw new CommissioningAccessDeniedException("Reviewer must differ from technician");
        }
        Instant now = clock.instant();
        if (expiresAt != null && !expiresAt.isAfter(now)) {
            throw new InvalidCommissioningTransitionException("expiresAt must be in the future");
        }
        CommissioningCase approved = new CommissioningCase(
                current.id(),
                current.organizationId(),
                current.siteId(),
                current.caseKey(),
                current.version(),
                CommissioningCaseStatus.APPROVED,
                current.capacityKw(),
                current.checklistVersion(),
                current.technicianUserId(),
                reviewerUserId.trim(),
                null,
                current.submittedAt(),
                now,
                expiresAt,
                current.createdAt(),
                now,
                current.evidence()
        );
        return store.saveCase(approved);
    }

    public CommissioningCase reject(String caseId, String reviewerUserId, String reason) {
        CommissioningCase current = requireCase(caseId);
        if (current.status() != CommissioningCaseStatus.SUBMITTED) {
            throw new InvalidCommissioningTransitionException("Only SUBMITTED cases can be rejected");
        }
        requireNonBlank(reviewerUserId, "reviewerUserId");
        requireNonBlank(reason, "reason");
        if (Objects.equals(current.technicianUserId(), reviewerUserId)) {
            throw new CommissioningAccessDeniedException("Reviewer must differ from technician");
        }
        Instant now = clock.instant();
        CommissioningCase rejected = new CommissioningCase(
                current.id(),
                current.organizationId(),
                current.siteId(),
                current.caseKey(),
                current.version(),
                CommissioningCaseStatus.REJECTED,
                current.capacityKw(),
                current.checklistVersion(),
                current.technicianUserId(),
                reviewerUserId.trim(),
                reason.trim(),
                current.submittedAt(),
                now,
                null,
                current.createdAt(),
                now,
                current.evidence()
        );
        return store.saveCase(rejected);
    }

    public List<CommissioningCase> history(String organizationId, String siteId, String caseKey) {
        return store.listVersions(organizationId, siteId, caseKey);
    }

    private CommissioningCase requireCase(String caseId) {
        requireNonBlank(caseId, "caseId");
        return store.findById(caseId)
                .orElseThrow(() -> new InvalidCommissioningTransitionException("Unknown case " + caseId));
    }

    private static Set<CommissioningEvidenceType> missing(Set<CommissioningEvidenceType> present) {
        EnumSet<CommissioningEvidenceType> missing = EnumSet.copyOf(REQUIRED_EVIDENCE);
        missing.removeAll(present);
        return missing;
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
