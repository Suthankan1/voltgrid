package com.voltgrid.station.application.receipt;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.tariff.TariffBillCalculator;
import com.voltgrid.station.application.tariff.TariffQuoteService;
import com.voltgrid.station.domain.receipt.ReceiptLifecycleStatus;
import com.voltgrid.station.domain.receipt.ReceiptPaymentStatus;
import com.voltgrid.station.domain.receipt.SessionReceipt;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.BillCalculation;
import com.voltgrid.station.domain.tariff.BillOutcome;
import com.voltgrid.station.domain.tariff.QuoteSnapshot;
import com.voltgrid.station.domain.tariff.SessionUsage;
import com.voltgrid.station.infrastructure.persistence.jpa.DriverSessionOwnershipJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SessionReceiptEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SessionReceiptJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SessionReceiptSequenceEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SessionReceiptSequenceJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Issues immutable session receipts from frozen tariff quote components.
 * Licensed payment capture stays disabled — receipts are UNSETTLED and must not be labeled paid invoices.
 */
@Service
public class SessionReceiptIssuanceService {

    private final SessionReceiptJpaRepository receipts;
    private final DriverSessionOwnershipJpaRepository sessionOwnership;
    private final SessionReceiptSequenceJpaRepository sequences;
    private final SessionReceiptMapper mapper;
    private final TariffQuoteService quotes;
    private final TariffBillCalculator calculator;
    private final TenantAuthorizationService authorization;
    private final AdministrativeAuditService audit;
    private final Clock clock;

    public SessionReceiptIssuanceService(
            SessionReceiptJpaRepository receipts,
            DriverSessionOwnershipJpaRepository sessionOwnership,
            SessionReceiptSequenceJpaRepository sequences,
            SessionReceiptMapper mapper,
            TariffQuoteService quotes,
            TariffBillCalculator calculator,
            TenantAuthorizationService authorization,
            AdministrativeAuditService audit,
            Clock clock
    ) {
        this.receipts = receipts;
        this.sessionOwnership = sessionOwnership;
        this.sequences = sequences;
        this.mapper = mapper;
        this.quotes = quotes;
        this.calculator = calculator;
        this.authorization = authorization;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public SessionReceipt issueFromQuote(
            String organizationId,
            String stationId,
            String transactionId,
            String quoteId,
            SessionUsage actualUsage
    ) {
        try {
            authorization.assertAuthorized(organizationId, Permission.RECEIPT_ISSUE);
        } catch (TenantAccessDeniedException denied) {
            audit.recordDeniedEvent(
                    "SESSION_RECEIPT_ISSUE",
                    actorId(),
                    "USER",
                    organizationId,
                    "RECEIPT",
                    stationId + "/" + transactionId,
                    "ISSUE",
                    denied.getMessage(),
                    null
            );
            throw denied;
        }

        if (stationId == null || stationId.isBlank() || transactionId == null || transactionId.isBlank()) {
            throw new IllegalArgumentException("stationId and transactionId are required");
        }
        if (quoteId == null || quoteId.isBlank()) {
            throw new IllegalArgumentException("quoteId is required");
        }

        var existingIssued = receipts.findByOrganizationIdAndStationIdAndTransactionIdAndLifecycleStatusAndAdjustsReceiptIdIsNull(
                organizationId, stationId, transactionId, ReceiptLifecycleStatus.ISSUED.name()
        );
        if (existingIssued.isPresent()) {
            return mapper.toDomain(existingIssued.get());
        }
        var existingPending = receipts.findByOrganizationIdAndStationIdAndTransactionIdAndLifecycleStatusAndAdjustsReceiptIdIsNull(
                organizationId, stationId, transactionId, ReceiptLifecycleStatus.PENDING.name()
        );
        if (existingPending.isPresent()) {
            return mapper.toDomain(existingPending.get());
        }

        QuoteSnapshot quote = quotes.requireQuote(organizationId, quoteId);
        BillCalculation bill = calculator.calculate(quote.components(), actualUsage, quote.roundingPolicy());

        Instant now = clock.instant();
        long sequence = nextSequence(organizationId);
        String receiptNumber = formatReceiptNumber(organizationId, sequence, now, quote.timezone());

        ReceiptLifecycleStatus lifecycle;
        Instant issuedAt;
        if (bill.outcome() == BillOutcome.CALCULATED) {
            lifecycle = ReceiptLifecycleStatus.ISSUED;
            issuedAt = now;
        } else {
            // Missing/invalid meters → pending placeholder, never a fabricated final total.
            lifecycle = ReceiptLifecycleStatus.PENDING;
            issuedAt = null;
        }

        SessionReceipt receipt = new SessionReceipt(
                "receipt_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId,
                receiptNumber,
                sequence,
                stationId,
                transactionId,
                quote.siteId(),
                quote.evseId(),
                quote.id(),
                quote.tariffVersionId(),
                quote.currency(),
                quote.timezone(),
                quote.roundingPolicy(),
                lifecycle,
                ReceiptPaymentStatus.UNSETTLED,
                null,
                quote.components(),
                actualUsage,
                bill,
                null,
                issuedAt,
                now,
                actorId()
        );

        SessionReceiptEntity saved = receipts.save(mapper.toNewEntity(receipt));
        audit.recordEvent(
                "SESSION_RECEIPT_ISSUE",
                actorId(),
                "USER",
                organizationId,
                "RECEIPT",
                saved.getId(),
                "ISSUE",
                "SUCCESS",
                null,
                AdministrativeAuditService.metadata(Map.of(
                        "action", "ISSUE",
                        "stationId", stationId,
                        "receiptId", saved.getId(),
                        "reason", lifecycle.name()
                ))
        );
        return mapper.toDomain(saved);
    }

    /**
     * Rejects in-place mutation of an issued receipt. Refund/credit notes are future linked rows.
     */
    @Transactional
    public void rejectMutation(String organizationId, String receiptId) {
        try {
            authorization.assertAuthorized(organizationId, Permission.RECEIPT_ISSUE);
        } catch (TenantAccessDeniedException denied) {
            audit.recordDeniedEvent(
                    "SESSION_RECEIPT_MUTATE",
                    actorId(),
                    "USER",
                    organizationId,
                    "RECEIPT",
                    receiptId,
                    "MUTATE",
                    denied.getMessage(),
                    null
            );
            throw denied;
        }
        audit.recordDeniedEvent(
                "SESSION_RECEIPT_MUTATE",
                actorId(),
                "USER",
                organizationId,
                "RECEIPT",
                receiptId,
                "MUTATE",
                "Immutable receipts cannot be rewritten; issue a linked adjustment later",
                null
        );
        throw new IllegalArgumentException(
                "Immutable receipts cannot be rewritten; issue a linked adjustment later"
        );
    }

    @Transactional(readOnly = true)
    public SessionReceipt requireReceipt(String organizationId, String receiptId) {
        authorization.assertAuthorized(organizationId, Permission.RECEIPT_READ);
        SessionReceiptEntity entity = receipts.findById(receiptId)
                .orElseThrow(() -> new IllegalArgumentException("Receipt not found: " + receiptId));
        if (!organizationId.equals(entity.getOrganizationId())) {
            throw new IllegalArgumentException("Receipt not found: " + receiptId);
        }
        return mapper.toDomain(entity);
    }

    @Transactional(readOnly = true)
    public SessionReceipt requireDriverReceipt(String organizationId, String receiptId) {
        authorization.assertAuthorized(organizationId, Permission.RECEIPT_READ);
        AuthenticatedUser user = SecurityContext.get();
        if (user == null || user.userId() == null || user.userId().isBlank()) {
            throw TenantAccessDeniedException.of(
                    "Authenticated driver required",
                    "ACCESS_DENIED",
                    organizationId,
                    "ORGANIZATION",
                    organizationId,
                    Permission.RECEIPT_READ.name()
            );
        }
        return receipts.findById(receiptId)
                .filter(receipt -> organizationId.equals(receipt.getOrganizationId()))
                .filter(receipt -> sessionOwnership.existsByOrganizationIdAndStationIdAndTransactionIdAndDriverSubjectId(
                        organizationId, receipt.getStationId(), receipt.getTransactionId(), user.userId()))
                .map(mapper::toDomain)
                .orElseThrow(() -> new IllegalArgumentException("Receipt not found: " + receiptId));
    }

    private long nextSequence(String organizationId) {
        SessionReceiptSequenceEntity sequence = sequences.findForUpdate(organizationId)
                .orElseGet(() -> sequences.save(new SessionReceiptSequenceEntity(organizationId, 1L)));
        long allocated = sequence.allocateNext();
        sequences.save(sequence);
        return allocated;
    }

    static String formatReceiptNumber(String organizationId, long sequence, Instant at, String timezone) {
        ZoneId zone;
        try {
            zone = ZoneId.of(timezone != null && !timezone.isBlank() ? timezone : "Asia/Colombo");
        } catch (Exception ignored) {
            zone = ZoneId.of("Asia/Colombo");
        }
        int year = ZonedDateTime.ofInstant(at, zone).getYear();
        String orgToken = organizationId.replaceAll("[^A-Za-z0-9]", "");
        if (orgToken.length() > 12) {
            orgToken = orgToken.substring(0, 12);
        }
        if (orgToken.isBlank()) {
            orgToken = "ORG";
        }
        return "VG-R-" + orgToken.toUpperCase() + "-" + year + "-" + String.format("%06d", sequence);
    }

    private static String actorId() {
        AuthenticatedUser user = SecurityContext.get();
        return user != null ? user.userId() : "SYSTEM";
    }
}
