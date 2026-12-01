package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WalletAccountJpaRepository extends JpaRepository<WalletAccountEntity, String> {

    Optional<WalletAccountEntity> findByOrganizationIdAndOwnerSubjectId(
            String organizationId,
            String ownerSubjectId
    );
}
