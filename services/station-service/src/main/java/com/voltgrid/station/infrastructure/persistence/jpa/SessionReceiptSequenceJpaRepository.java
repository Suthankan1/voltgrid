package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SessionReceiptSequenceJpaRepository extends JpaRepository<SessionReceiptSequenceEntity, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select seq from SessionReceiptSequenceEntity seq where seq.organizationId = :organizationId")
    Optional<SessionReceiptSequenceEntity> findForUpdate(@Param("organizationId") String organizationId);
}
