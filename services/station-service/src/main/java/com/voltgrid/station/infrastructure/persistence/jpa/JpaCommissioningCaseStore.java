package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.host.CommissioningCaseStore;
import com.voltgrid.station.domain.host.CommissioningCase;
import com.voltgrid.station.domain.host.CommissioningCaseStatus;
import com.voltgrid.station.domain.host.CommissioningEvidence;
import com.voltgrid.station.domain.host.CommissioningEvidenceType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable HOST-02 commissioning store on Flyway V35 {@code commissioning_cases} / {@code commissioning_evidence}.
 * CommercialActivationGate remains separately disabled; activation uses {@code CommissioningActivationGate}.
 */
@Component
public class JpaCommissioningCaseStore implements CommissioningCaseStore {

    private final CommissioningCaseJpaRepository caseRepository;
    private final CommissioningEvidenceJpaRepository evidenceRepository;

    public JpaCommissioningCaseStore(
            CommissioningCaseJpaRepository caseRepository,
            CommissioningEvidenceJpaRepository evidenceRepository
    ) {
        this.caseRepository = caseRepository;
        this.evidenceRepository = evidenceRepository;
    }

    @Override
    @Transactional
    public CommissioningCase saveCase(CommissioningCase commissioningCase) {
        Optional<CommissioningCaseEntity> existing = caseRepository.findById(commissioningCase.id());
        if (existing.isPresent()) {
            CommissioningCaseEntity entity = existing.get();
            entity.replaceMutableState(
                    commissioningCase.status().name(),
                    commissioningCase.capacityKw(),
                    commissioningCase.checklistVersion(),
                    commissioningCase.technicianUserId(),
                    commissioningCase.reviewerUserId(),
                    commissioningCase.rejectionReason(),
                    commissioningCase.submittedAt(),
                    commissioningCase.reviewedAt(),
                    commissioningCase.expiresAt(),
                    commissioningCase.updatedAt()
            );
            caseRepository.saveAndFlush(entity);
        } else {
            caseRepository.saveAndFlush(fromDomain(commissioningCase));
        }
        return hydrate(commissioningCase.id()).orElseThrow();
    }

    @Override
    @Transactional
    public CommissioningEvidence saveEvidence(CommissioningEvidence evidence) {
        Optional<CommissioningEvidenceEntity> existing = evidenceRepository.findByCaseIdAndEvidenceType(
                evidence.caseId(),
                evidence.evidenceType().name()
        );
        if (existing.isPresent()) {
            CommissioningEvidenceEntity entity = existing.get();
            entity.replaceReference(
                    evidence.id(),
                    evidence.referenceUri(),
                    evidence.contentSha256(),
                    evidence.recordedBy(),
                    evidence.recordedAt()
            );
            evidenceRepository.saveAndFlush(entity);
        } else {
            evidenceRepository.saveAndFlush(new CommissioningEvidenceEntity(
                    evidence.id(),
                    evidence.caseId(),
                    evidence.evidenceType().name(),
                    evidence.referenceUri(),
                    evidence.contentSha256(),
                    evidence.recordedBy(),
                    evidence.recordedAt(),
                    evidence.recordedAt()
            ));
        }
        return evidence;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CommissioningCase> findById(String caseId) {
        return hydrate(caseId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CommissioningCase> findLatest(String organizationId, String siteId, String caseKey) {
        return caseRepository.findFirstByOrganizationIdAndSiteIdAndCaseKeyOrderByVersionDesc(
                        organizationId, siteId, caseKey)
                .map(entity -> toDomain(entity, loadEvidence(entity.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommissioningCase> listVersions(String organizationId, String siteId, String caseKey) {
        return caseRepository.findByOrganizationIdAndSiteIdAndCaseKeyOrderByVersionDesc(
                        organizationId, siteId, caseKey)
                .stream()
                .map(entity -> toDomain(entity, loadEvidence(entity.getId())))
                .toList();
    }

    private Optional<CommissioningCase> hydrate(String caseId) {
        return caseRepository.findById(caseId)
                .map(entity -> toDomain(entity, loadEvidence(caseId)));
    }

    private List<CommissioningEvidence> loadEvidence(String caseId) {
        return evidenceRepository.findByCaseIdOrderByEvidenceTypeAsc(caseId).stream()
                .map(JpaCommissioningCaseStore::toEvidence)
                .toList();
    }

    private static CommissioningCase toDomain(
            CommissioningCaseEntity entity,
            List<CommissioningEvidence> evidence
    ) {
        return new CommissioningCase(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getSiteId(),
                entity.getCaseKey(),
                entity.getVersion(),
                CommissioningCaseStatus.valueOf(entity.getStatus()),
                entity.getCapacityKw(),
                entity.getChecklistVersion(),
                entity.getTechnicianUserId(),
                entity.getReviewerUserId(),
                entity.getRejectionReason(),
                entity.getSubmittedAt(),
                entity.getReviewedAt(),
                entity.getExpiresAt(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                evidence
        );
    }

    private static CommissioningCaseEntity fromDomain(CommissioningCase commissioningCase) {
        return new CommissioningCaseEntity(
                commissioningCase.id(),
                commissioningCase.organizationId(),
                commissioningCase.siteId(),
                commissioningCase.caseKey(),
                commissioningCase.version(),
                commissioningCase.status().name(),
                commissioningCase.capacityKw(),
                commissioningCase.checklistVersion(),
                commissioningCase.technicianUserId(),
                commissioningCase.reviewerUserId(),
                commissioningCase.rejectionReason(),
                commissioningCase.submittedAt(),
                commissioningCase.reviewedAt(),
                commissioningCase.expiresAt(),
                commissioningCase.createdAt(),
                commissioningCase.updatedAt()
        );
    }

    private static CommissioningEvidence toEvidence(CommissioningEvidenceEntity entity) {
        return new CommissioningEvidence(
                entity.getId(),
                entity.getCaseId(),
                CommissioningEvidenceType.valueOf(entity.getEvidenceType()),
                entity.getReferenceUri(),
                entity.getContentSha256(),
                entity.getRecordedBy(),
                entity.getRecordedAt()
        );
    }
}
