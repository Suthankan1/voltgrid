package com.voltgrid.operations.infrastructure.persistence.sla;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SlaObservationWindowJpaRepository extends JpaRepository<SlaObservationWindowEntity, String> {
}
