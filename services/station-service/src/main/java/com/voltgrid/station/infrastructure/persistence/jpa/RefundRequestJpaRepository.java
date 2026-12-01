package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface RefundRequestJpaRepository extends JpaRepository<RefundRequestEntity, String> {

    Optional<RefundRequestEntity> findByOrganizationIdAndIdempotencyKey(
            String organizationId,
            String idempotencyKey
    );

    List<RefundRequestEntity> findByOrganizationIdAndReceiptId(String organizationId, String receiptId);

    @Query("""
            select coalesce(sum(refund.amountLkr), 0)
            from RefundRequestEntity refund
            where refund.organizationId = :organizationId
              and refund.receiptId = :receiptId
              and refund.status in ('REQUESTED', 'APPROVED_LOCAL')
            """)
    BigDecimal sumOpenOrApprovedAmount(
            @Param("organizationId") String organizationId,
            @Param("receiptId") String receiptId
    );
}
