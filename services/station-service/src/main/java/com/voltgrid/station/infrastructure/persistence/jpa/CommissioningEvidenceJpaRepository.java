package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CommissioningEvidenceJpaRepository extends JpaRepository<CommissioningEvidenceEntity, String> {

    List<CommissioningEvidenceEntity> findByCaseIdOrderByEvidenceTypeAsc(String caseId);

    Optional<CommissioningEvidenceEntity> findByCaseIdAndEvidenceType(String caseId, String evidenceType);
}
