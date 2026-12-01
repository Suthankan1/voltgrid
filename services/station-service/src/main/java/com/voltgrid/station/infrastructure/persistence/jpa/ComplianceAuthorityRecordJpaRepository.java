package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ComplianceAuthorityRecordJpaRepository extends JpaRepository<ComplianceAuthorityRecordEntity, String> {

    @Query("""
            select record from ComplianceAuthorityRecordEntity record
            where record.organizationId = :organizationId
            order by record.authorityType asc, record.version desc
            """)
    List<ComplianceAuthorityRecordEntity> findByOrganizationIdOrderByTypeAndVersionDesc(
            @Param("organizationId") String organizationId
    );
}
