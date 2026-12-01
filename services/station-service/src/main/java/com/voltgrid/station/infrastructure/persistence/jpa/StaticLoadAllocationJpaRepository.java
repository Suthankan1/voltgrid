package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StaticLoadAllocationJpaRepository extends JpaRepository<StaticLoadAllocationEntity, String> {

    List<StaticLoadAllocationEntity> findBySiteIdAndImportLimitId(String siteId, String importLimitId);
}
