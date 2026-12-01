package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LicensedGatewayPaymentIntentJpaRepository
        extends JpaRepository<LicensedGatewayPaymentIntentEntity, String> {

    Optional<LicensedGatewayPaymentIntentEntity> findByOrganizationIdAndIdempotencyKey(
            String organizationId,
            String idempotencyKey
    );
}
