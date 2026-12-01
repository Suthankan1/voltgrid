package com.voltgrid.authorization.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlugAndChargeCertificateJpaRepository
        extends JpaRepository<PlugAndChargeCertificateEntity, String> {

    Optional<PlugAndChargeCertificateEntity> findByFingerprintSha256(String fingerprintSha256);

    List<PlugAndChargeCertificateEntity> findByOrganizationIdOrderByCreatedAtAsc(String organizationId);
}
