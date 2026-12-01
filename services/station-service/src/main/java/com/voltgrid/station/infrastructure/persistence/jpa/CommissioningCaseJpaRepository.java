package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CommissioningCaseJpaRepository extends JpaRepository<CommissioningCaseEntity, String> {

    Optional<CommissioningCaseEntity> findFirstByOrganizationIdAndSiteIdAndCaseKeyOrderByVersionDesc(
            String organizationId,
            String siteId,
            String caseKey
    );

    List<CommissioningCaseEntity> findByOrganizationIdAndSiteIdAndCaseKeyOrderByVersionDesc(
            String organizationId,
            String siteId,
            String caseKey
    );
}
