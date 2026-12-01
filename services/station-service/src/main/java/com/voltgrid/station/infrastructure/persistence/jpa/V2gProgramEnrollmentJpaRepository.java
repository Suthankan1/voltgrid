package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface V2gProgramEnrollmentJpaRepository extends JpaRepository<V2gProgramEnrollmentEntity, String> {

    List<V2gProgramEnrollmentEntity> findBySiteIdOrderByCreatedAtAsc(String siteId);
}
