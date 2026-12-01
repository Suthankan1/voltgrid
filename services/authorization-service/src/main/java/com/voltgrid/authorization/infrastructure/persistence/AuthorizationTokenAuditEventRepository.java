package com.voltgrid.authorization.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AuthorizationTokenAuditEventRepository
        extends JpaRepository<AuthorizationTokenAuditEventEntity, UUID> {

    List<AuthorizationTokenAuditEventEntity> findByTokenIdOrderByCreatedAtAsc(UUID tokenId);
}
