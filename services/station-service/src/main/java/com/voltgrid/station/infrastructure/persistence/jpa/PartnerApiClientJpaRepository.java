package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PartnerApiClientJpaRepository extends JpaRepository<PartnerApiClientEntity, String> {

    Optional<PartnerApiClientEntity> findByKeyFingerprintSha256(String keyFingerprintSha256);

    List<PartnerApiClientEntity> findByOrganizationIdOrderByCreatedAtAsc(String organizationId);
}
