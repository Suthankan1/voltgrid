package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrganizationMembershipJpaRepository
        extends JpaRepository<OrganizationMembershipEntity, String> {

    List<OrganizationMembershipEntity> findByOrganizationId(String organizationId);

    List<OrganizationMembershipEntity> findByOrganizationIdOrderByIdAsc(String organizationId, Pageable pageable);

    long countByOrganizationIdAndRoleAndStatus(String organizationId, String role, String status);

    List<OrganizationMembershipEntity> findByUserId(String userId);

    List<OrganizationMembershipEntity> findByUserIdOrderByIdAsc(String userId, Pageable pageable);

    Optional<OrganizationMembershipEntity> findByOrganizationIdAndUserId(String organizationId, String userId);
}
