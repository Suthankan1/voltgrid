package com.voltgrid.station.application.refund;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.ledger.FinancialLedgerService;
import com.voltgrid.station.application.receipt.SessionReceiptIssuanceService;
import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.receipt.ReceiptLifecycleStatus;
import com.voltgrid.station.domain.receipt.SessionReceipt;
import com.voltgrid.station.domain.refund.ProviderPayoutStatus;
import com.voltgrid.station.domain.refund.RefundRequest;
import com.voltgrid.station.domain.refund.RefundStatus;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.TariffVersion;
import com.voltgrid.station.infrastructure.persistence.jpa.RefundRequestEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.RefundRequestJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Local refund requests against ISSUED receipts. Provider payout remains DISABLED (no real funds).
 * Over-refund and missing receipts are rejected or routed to review — history is never rewritten.
 */
@Service
public class RefundRequestService {

    private final RefundRequestJpaRepository refunds;
    private final SessionReceiptIssuanceService receipts;
    private final FinancialLedgerService ledger;
    private final TenantAuthorizationService authorization;
    private final AdministrativeAuditService audit;
    private final Clock clock;

    public RefundRequestService(
            RefundRequestJpaRepository refunds,
            SessionReceiptIssuanceService receipts,
            FinancialLedgerService ledger,
            TenantAuthorizationService authorization,
            AdministrativeAuditService audit,
            Clock clock
    ) {
        this.refunds = refunds;
        this.receipts = receipts;
        this.ledger = ledger;
        this.authorization = authorization;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public RefundRequest requestRefund(
            String organizationId,
            String receiptId,
            BigDecimal amountLkr,
            String reasonCode,
            String idempotencyKey
    ) {
        try {
            authorization.assertAuthorized(organizationId, Permission.REFUND_MANAGE);
        } catch (TenantAccessDeniedException denied) {
            audit.recordDeniedEvent(
                    "REFUND_REQUEST",
                    actorId(),
                    "USER",
                    organizationId,
                    "REFUND",
                    receiptId,
                    "REQUEST",
                    denied.getMessage(),
                    null
            );
            throw denied;
        }

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("idempotencyKey is required");
        }
        var existing = refunds.findByOrganizationIdAndIdempotencyKey(organizationId, idempotencyKey);
        if (existing.isPresent()) {
            return toDomain(existing.get());
        }

        SessionReceipt receipt = receipts.requireReceipt(organizationId, receiptId);
        if (receipt.lifecycleStatus() != ReceiptLifecycleStatus.ISSUED) {
            throw new IllegalArgumentException("Refunds require an ISSUED receipt");
        }
        if (amountLkr == null || amountLkr.signum() <= 0) {
            throw new IllegalArgumentException("amountLkr must be positive");
        }
        BigDecimal amount = amountLkr.setScale(2);

        BigDecimal already = refunds.sumOpenOrApprovedAmount(organizationId, receiptId);
        if (already == null) {
            already = BigDecimal.ZERO;
        }
        if (already.add(amount).compareTo(receipt.bill().totalLkr()) > 0) {
            throw new IllegalArgumentException("Refund would exceed receipt total");
        }

        String refundId = "refund_" + UUID.randomUUID().toString().replace("-", "");
        String ledgerGroup = ledger.recordBalancedPair(
                organizationId,
                FinancialLedgerService.ACCOUNT_REFUND_LIABILITY,
                FinancialLedgerService.ACCOUNT_REVENUE,
                amount,
                "REFUND",
                refundId,
                receipt.stationId(),
                receipt.transactionId(),
                receipt.id(),
                "refund:" + idempotencyKey
        );

        RefundRequestEntity entity = new RefundRequestEntity(
                refundId,
                organizationId,
                receipt.id(),
                receipt.stationId(),
                receipt.transactionId(),
                amount,
                TariffVersion.CURRENCY_LKR,
                RefundStatus.APPROVED_LOCAL.name(),
                reasonCode,
                ProviderPayoutStatus.DISABLED.name(),
                ledgerGroup,
                idempotencyKey,
                actorId()
        );
        RefundRequestEntity saved = refunds.save(entity);
        audit.recordEvent(
                "REFUND_REQUEST",
                actorId(),
                "USER",
                organizationId,
                "REFUND",
                saved.getId(),
                "REQUEST",
                "SUCCESS",
                null,
                AdministrativeAuditService.metadata(Map.of(
                        "action", "REQUEST",
                        "receiptId", receiptId,
                        "stationId", receipt.stationId(),
                        "reason", reasonCode
                ))
        );
        return toDomain(saved);
    }

    @Transactional(readOnly = true)
    public ProviderPayoutStatus providerPayoutStatus() {
        return ProviderPayoutStatus.DISABLED;
    }

    @Transactional(readOnly = true)
    public List<RefundRequest> listForReceipt(String organizationId, String receiptId) {
        authorization.assertAuthorized(organizationId, Permission.REFUND_MANAGE);
        return refunds.findByOrganizationIdAndReceiptId(organizationId, receiptId).stream()
                .map(RefundRequestService::toDomain)
                .toList();
    }

    @Transactional(readOnly = true)
    public RefundRequest requireRefund(String organizationId, String refundId) {
        authorization.assertAuthorized(organizationId, Permission.REFUND_MANAGE);
        RefundRequestEntity entity = refunds.findById(refundId)
                .orElseThrow(() -> TenantAccessDeniedException.of(
                        "Refund not found",
                        "ACCESS_DENIED",
                        organizationId,
                        "REFUND",
                        refundId,
                        Permission.REFUND_MANAGE.name()
                ));
        if (!entity.getOrganizationId().equals(organizationId)) {
            throw TenantAccessDeniedException.of(
                    "Refund not in active organization",
                    "ACCESS_DENIED",
                    organizationId,
                    "REFUND",
                    refundId,
                    Permission.REFUND_MANAGE.name()
            );
        }
        return toDomain(entity);
    }

    private static RefundRequest toDomain(RefundRequestEntity entity) {
        return new RefundRequest(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getReceiptId(),
                entity.getStationId(),
                entity.getTransactionId(),
                entity.getAmountLkr(),
                entity.getCurrency(),
                RefundStatus.valueOf(entity.getStatus()),
                entity.getReasonCode(),
                ProviderPayoutStatus.valueOf(entity.getProviderPayoutStatus()),
                entity.getLedgerGroupId(),
                entity.getIdempotencyKey(),
                entity.getCreatedAt(),
                entity.getCreatedBy()
        );
    }

    private static String actorId() {
        AuthenticatedUser user = SecurityContext.get();
        return user != null ? user.userId() : "SYSTEM";
    }
}
