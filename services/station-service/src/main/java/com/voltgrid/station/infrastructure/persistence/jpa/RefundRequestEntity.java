package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "refund_requests")
public class RefundRequestEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private String id;

    @Column(name = "organization_id", nullable = false, updatable = false)
    private String organizationId;

    @Column(name = "receipt_id", nullable = false, updatable = false)
    private String receiptId;

    @Column(name = "station_id", nullable = false, updatable = false)
    private String stationId;

    @Column(name = "transaction_id", nullable = false, updatable = false)
    private String transactionId;

    @Column(name = "amount_lkr", nullable = false, updatable = false)
    private BigDecimal amountLkr;

    @Column(name = "currency", nullable = false, updatable = false)
    private String currency;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "reason_code", nullable = false, updatable = false)
    private String reasonCode;

    @Column(name = "provider_payout_status", nullable = false)
    private String providerPayoutStatus;

    @Column(name = "ledger_group_id")
    private String ledgerGroupId;

    @Column(name = "idempotency_key", nullable = false, updatable = false)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "created_by", nullable = false, updatable = false)
    private String createdBy;

    protected RefundRequestEntity() {}

    public RefundRequestEntity(
            String id,
            String organizationId,
            String receiptId,
            String stationId,
            String transactionId,
            BigDecimal amountLkr,
            String currency,
            String status,
            String reasonCode,
            String providerPayoutStatus,
            String ledgerGroupId,
            String idempotencyKey,
            String createdBy
    ) {
        this.id = id;
        this.organizationId = organizationId;
        this.receiptId = receiptId;
        this.stationId = stationId;
        this.transactionId = transactionId;
        this.amountLkr = amountLkr;
        this.currency = currency;
        this.status = status;
        this.reasonCode = reasonCode;
        this.providerPayoutStatus = providerPayoutStatus;
        this.ledgerGroupId = ledgerGroupId;
        this.idempotencyKey = idempotencyKey;
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getOrganizationId() { return organizationId; }
    public String getReceiptId() { return receiptId; }
    public String getStationId() { return stationId; }
    public String getTransactionId() { return transactionId; }
    public BigDecimal getAmountLkr() { return amountLkr; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public String getReasonCode() { return reasonCode; }
    public String getProviderPayoutStatus() { return providerPayoutStatus; }
    public String getLedgerGroupId() { return ledgerGroupId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
}
