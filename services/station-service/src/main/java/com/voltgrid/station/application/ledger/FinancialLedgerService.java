package com.voltgrid.station.application.ledger;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.ledger.FinancialLedgerEntry;
import com.voltgrid.station.domain.ledger.LedgerEntryType;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.TariffVersion;
import com.voltgrid.station.infrastructure.persistence.jpa.FinancialLedgerEntryEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.FinancialLedgerEntryJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Append-only balanced LKR journal. Does not rewrite history or move real money.
 */
@Service
public class FinancialLedgerService {

    public static final String ACCOUNT_RECEIVABLE = "AR_SESSION";
    public static final String ACCOUNT_REVENUE = "REVENUE_CHARGING";
    public static final String ACCOUNT_REFUND_LIABILITY = "REFUND_LIABILITY";
    public static final String ACCOUNT_CASH_CLEARING = "CASH_CLEARING_DISABLED";

    private final FinancialLedgerEntryJpaRepository repository;
    private final TenantAuthorizationService authorization;
    private final Clock clock;

    public FinancialLedgerService(
            FinancialLedgerEntryJpaRepository repository,
            TenantAuthorizationService authorization,
            Clock clock
    ) {
        this.repository = repository;
        this.authorization = authorization;
        this.clock = clock;
    }

    @Transactional
    public String recordBalancedPair(
            String organizationId,
            String debitAccount,
            String creditAccount,
            BigDecimal amountLkr,
            String referenceType,
            String referenceId,
            String stationId,
            String transactionId,
            String receiptId,
            String idempotencyKeyPrefix
    ) {
        authorization.assertAuthorized(organizationId, Permission.LEDGER_WRITE);
        if (amountLkr == null || amountLkr.signum() <= 0) {
            throw new IllegalArgumentException("amountLkr must be positive");
        }
        BigDecimal amount = amountLkr.setScale(2);

        String debitKey = idempotencyKeyPrefix + ":DEBIT";
        var existingDebit = repository.findByOrganizationIdAndIdempotencyKey(organizationId, debitKey);
        if (existingDebit.isPresent()) {
            return existingDebit.get().getEntryGroupId();
        }

        String groupId = "lg_" + UUID.randomUUID().toString().replace("-", "");
        Instant now = clock.instant();
        String actor = actorId();

        FinancialLedgerEntry debit = new FinancialLedgerEntry(
                "le_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId,
                groupId,
                LedgerEntryType.DEBIT,
                amount,
                TariffVersion.CURRENCY_LKR,
                debitAccount,
                referenceType,
                referenceId,
                stationId,
                transactionId,
                receiptId,
                debitKey,
                now,
                actor
        );
        FinancialLedgerEntry credit = new FinancialLedgerEntry(
                "le_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId,
                groupId,
                LedgerEntryType.CREDIT,
                amount,
                TariffVersion.CURRENCY_LKR,
                creditAccount,
                referenceType,
                referenceId,
                stationId,
                transactionId,
                receiptId,
                idempotencyKeyPrefix + ":CREDIT",
                now,
                actor
        );

        repository.save(toEntity(debit));
        repository.save(toEntity(credit));
        assertGroupBalanced(organizationId, groupId);
        return groupId;
    }

    @Transactional(readOnly = true)
    public List<FinancialLedgerEntry> listGroup(String organizationId, String entryGroupId) {
        authorization.assertAuthorized(organizationId, Permission.LEDGER_READ);
        return repository.findByOrganizationIdAndEntryGroupIdOrderByCreatedAtAsc(organizationId, entryGroupId)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    public void assertGroupBalanced(String organizationId, String entryGroupId) {
        List<FinancialLedgerEntryEntity> rows =
                repository.findByOrganizationIdAndEntryGroupIdOrderByCreatedAtAsc(organizationId, entryGroupId);
        BigDecimal debits = BigDecimal.ZERO;
        BigDecimal credits = BigDecimal.ZERO;
        for (FinancialLedgerEntryEntity row : rows) {
            if ("DEBIT".equals(row.getEntryType())) {
                debits = debits.add(row.getAmountLkr());
            } else if ("CREDIT".equals(row.getEntryType())) {
                credits = credits.add(row.getAmountLkr());
            } else {
                throw new IllegalStateException("Unknown ledger entry type: " + row.getEntryType());
            }
        }
        if (debits.compareTo(credits) != 0) {
            throw new IllegalStateException("Unbalanced ledger group " + entryGroupId);
        }
    }

    static boolean amountsBalance(List<FinancialLedgerEntry> entries) {
        BigDecimal debits = BigDecimal.ZERO;
        BigDecimal credits = BigDecimal.ZERO;
        for (FinancialLedgerEntry entry : entries) {
            if (entry.entryType() == LedgerEntryType.DEBIT) {
                debits = debits.add(entry.amountLkr());
            } else {
                credits = credits.add(entry.amountLkr());
            }
        }
        return debits.compareTo(credits) == 0 && debits.signum() > 0;
    }

    private FinancialLedgerEntryEntity toEntity(FinancialLedgerEntry entry) {
        return new FinancialLedgerEntryEntity(
                entry.id(),
                entry.organizationId(),
                entry.entryGroupId(),
                entry.entryType().name(),
                entry.amountLkr(),
                entry.currency(),
                entry.accountCode(),
                entry.referenceType(),
                entry.referenceId(),
                entry.stationId(),
                entry.transactionId(),
                entry.receiptId(),
                entry.idempotencyKey(),
                entry.createdBy()
        );
    }

    private FinancialLedgerEntry toDomain(FinancialLedgerEntryEntity entity) {
        return new FinancialLedgerEntry(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getEntryGroupId(),
                LedgerEntryType.valueOf(entity.getEntryType()),
                entity.getAmountLkr(),
                entity.getCurrency(),
                entity.getAccountCode(),
                entity.getReferenceType(),
                entity.getReferenceId(),
                entity.getStationId(),
                entity.getTransactionId(),
                entity.getReceiptId(),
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
