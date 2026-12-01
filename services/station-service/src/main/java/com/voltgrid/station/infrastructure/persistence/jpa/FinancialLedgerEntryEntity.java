package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "financial_ledger_entries")
public class FinancialLedgerEntryEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private String id;

    @Column(name = "organization_id", nullable = false, updatable = false)
    private String organizationId;

    @Column(name = "entry_group_id", nullable = false, updatable = false)
    private String entryGroupId;

    @Column(name = "entry_type", nullable = false, updatable = false)
    private String entryType;

    @Column(name = "amount_lkr", nullable = false, updatable = false)
    private BigDecimal amountLkr;

    @Column(name = "currency", nullable = false, updatable = false)
    private String currency;

    @Column(name = "account_code", nullable = false, updatable = false)
    private String accountCode;

    @Column(name = "reference_type", nullable = false, updatable = false)
    private String referenceType;

    @Column(name = "reference_id", nullable = false, updatable = false)
    private String referenceId;

    @Column(name = "station_id", updatable = false)
    private String stationId;

    @Column(name = "transaction_id", updatable = false)
    private String transactionId;

    @Column(name = "receipt_id", updatable = false)
    private String receiptId;

    @Column(name = "idempotency_key", nullable = false, updatable = false)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "created_by", nullable = false, updatable = false)
    private String createdBy;

    protected FinancialLedgerEntryEntity() {}

    public FinancialLedgerEntryEntity(
            String id,
            String organizationId,
            String entryGroupId,
            String entryType,
            BigDecimal amountLkr,
            String currency,
            String accountCode,
            String referenceType,
            String referenceId,
            String stationId,
            String transactionId,
            String receiptId,
            String idempotencyKey,
            String createdBy
    ) {
        this.id = id;
        this.organizationId = organizationId;
        this.entryGroupId = entryGroupId;
        this.entryType = entryType;
        this.amountLkr = amountLkr;
        this.currency = currency;
        this.accountCode = accountCode;
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.stationId = stationId;
        this.transactionId = transactionId;
        this.receiptId = receiptId;
        this.idempotencyKey = idempotencyKey;
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getOrganizationId() { return organizationId; }
    public String getEntryGroupId() { return entryGroupId; }
    public String getEntryType() { return entryType; }
    public BigDecimal getAmountLkr() { return amountLkr; }
    public String getCurrency() { return currency; }
    public String getAccountCode() { return accountCode; }
    public String getReferenceType() { return referenceType; }
    public String getReferenceId() { return referenceId; }
    public String getStationId() { return stationId; }
    public String getTransactionId() { return transactionId; }
    public String getReceiptId() { return receiptId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
}
