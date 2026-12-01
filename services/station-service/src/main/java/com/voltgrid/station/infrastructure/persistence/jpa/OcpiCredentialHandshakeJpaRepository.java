package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OcpiCredentialHandshakeJpaRepository
        extends JpaRepository<OcpiCredentialHandshakeEntity, String> {

    List<OcpiCredentialHandshakeEntity> findByOrganizationIdOrderByCreatedAtAsc(String organizationId);
}
