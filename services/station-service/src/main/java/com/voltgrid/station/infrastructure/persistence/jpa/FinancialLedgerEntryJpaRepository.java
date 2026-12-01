package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FinancialLedgerEntryJpaRepository extends JpaRepository<FinancialLedgerEntryEntity, String> {

    Optional<FinancialLedgerEntryEntity> findByOrganizationIdAndIdempotencyKey(
            String organizationId,
            String idempotencyKey
    );

    List<FinancialLedgerEntryEntity> findByOrganizationIdAndEntryGroupIdOrderByCreatedAtAsc(
            String organizationId,
            String entryGroupId
    );
}
