package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LankaQrPaymentIntentJpaRepository extends JpaRepository<LankaQrPaymentIntentEntity, String> {

    Optional<LankaQrPaymentIntentEntity> findByOrganizationIdAndOrderReference(
            String organizationId,
            String orderReference
    );
}
