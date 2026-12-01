package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PartnerApiIdempotencyKeyJpaRepository
        extends JpaRepository<PartnerApiIdempotencyKeyEntity, PartnerApiIdempotencyKeyEntity.Pk> {
}
