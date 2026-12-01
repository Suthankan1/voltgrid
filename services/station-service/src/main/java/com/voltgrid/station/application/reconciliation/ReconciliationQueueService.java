package com.voltgrid.station.application.reconciliation;

import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.reconciliation.DiscrepancyStatus;
import com.voltgrid.station.domain.reconciliation.DiscrepancyType;
import com.voltgrid.station.domain.reconciliation.ReconciliationDiscrepancy;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.TariffVersion;
import com.voltgrid.station.infrastructure.persistence.jpa.ReconciliationDiscrepancyEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ReconciliationDiscrepancyJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

/**
 * Discrepancy queue for gateway/session/receipt mismatches. Does not invent settlement balances.
 */
@Service
public class ReconciliationQueueService {

    private final ReconciliationDiscrepancyJpaRepository discrepancies;
    private final TenantAuthorizationService authorization;
    private final Clock clock;

    public ReconciliationQueueService(
            ReconciliationDiscrepancyJpaRepository discrepancies,
            TenantAuthorizationService authorization,
            Clock clock
    ) {
        this.discrepancies = discrepancies;
        this.authorization = authorization;
        this.clock = clock;
    }

    @Transactional
    public ReconciliationDiscrepancy open(
            String organizationId,
            DiscrepancyType type,
            BigDecimal expectedAmountLkr,
            BigDecimal observedAmountLkr,
            String stationId,
            String transactionId,
            String receiptId,
            String providerEventId,
            String details
    ) {
        authorization.assertAuthorized(organizationId, Permission.RECONCILE_MANAGE);
        ReconciliationDiscrepancyEntity entity = new ReconciliationDiscrepancyEntity(
                "recon_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId,
                type.name(),
                DiscrepancyStatus.OPEN.name(),
                TariffVersion.CURRENCY_LKR,
                expectedAmountLkr,
                observedAmountLkr,
                stationId,
                transactionId,
                receiptId,
                providerEventId,
                details
        );
        return toDomain(discrepancies.save(entity));
    }

    @Transactional(readOnly = true)
    public List<ReconciliationDiscrepancy> listOpen(String organizationId) {
        authorization.assertAuthorized(organizationId, Permission.RECONCILE_MANAGE);
        return discrepancies.findByOrganizationIdAndStatusOrderByCreatedAtDesc(
                        organizationId, DiscrepancyStatus.OPEN.name()
                ).stream()
                .map(this::toDomain)
                .toList();
    }

    private ReconciliationDiscrepancy toDomain(ReconciliationDiscrepancyEntity entity) {
        return new ReconciliationDiscrepancy(
                entity.getId(),
                entity.getOrganizationId(),
                DiscrepancyType.valueOf(entity.getDiscrepancyType()),
                DiscrepancyStatus.valueOf(entity.getStatus()),
                entity.getCurrency(),
                entity.getExpectedAmountLkr(),
                entity.getObservedAmountLkr(),
                entity.getStationId(),
                entity.getTransactionId(),
                entity.getReceiptId(),
                entity.getProviderEventId(),
                entity.getDetails(),
                entity.getCreatedAt(),
                entity.getResolvedAt()
        );
    }
}
