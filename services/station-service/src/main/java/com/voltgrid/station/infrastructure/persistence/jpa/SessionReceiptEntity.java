package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "session_receipts")
public class SessionReceiptEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private String id;

    @Column(name = "organization_id", nullable = false, updatable = false)
    private String organizationId;

    @Column(name = "receipt_number", nullable = false, updatable = false)
    private String receiptNumber;

    @Column(name = "receipt_sequence", nullable = false, updatable = false)
    private long receiptSequence;

    @Column(name = "station_id", nullable = false, updatable = false)
    private String stationId;

    @Column(name = "transaction_id", nullable = false, updatable = false)
    private String transactionId;

    @Column(name = "site_id", updatable = false)
    private String siteId;

    @Column(name = "evse_id", updatable = false)
    private Integer evseId;

    @Column(name = "quote_id", updatable = false)
    private String quoteId;

    @Column(name = "tariff_version_id", nullable = false, updatable = false)
    private String tariffVersionId;

    @Column(name = "currency", nullable = false, updatable = false)
    private String currency;

    @Column(name = "timezone", nullable = false, updatable = false)
    private String timezone;

    @Column(name = "rounding_policy", nullable = false, updatable = false)
    private String roundingPolicy;

    @Column(name = "lifecycle_status", nullable = false, updatable = false)
    private String lifecycleStatus;

    @Column(name = "payment_status", nullable = false, updatable = false)
    private String paymentStatus;

    @Column(name = "payment_intent_id", updatable = false)
    private String paymentIntentId;

    @Column(name = "components_json", nullable = false, updatable = false)
    private String componentsJson;

    @Column(name = "usage_json", nullable = false, updatable = false)
    private String usageJson;

    @Column(name = "bill_json", nullable = false, updatable = false)
    private String billJson;

    @Column(name = "total_lkr", nullable = false, updatable = false)
    private BigDecimal totalLkr;

    @Column(name = "adjusts_receipt_id", updatable = false)
    private String adjustsReceiptId;

    @Column(name = "issued_at", updatable = false)
    private Instant issuedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "created_by", nullable = false, updatable = false)
    private String createdBy;

    protected SessionReceiptEntity() {}

    public SessionReceiptEntity(
            String id,
            String organizationId,
            String receiptNumber,
            long receiptSequence,
            String stationId,
            String transactionId,
            String siteId,
            Integer evseId,
            String quoteId,
            String tariffVersionId,
            String currency,
            String timezone,
            String roundingPolicy,
            String lifecycleStatus,
            String paymentStatus,
            String paymentIntentId,
            String componentsJson,
            String usageJson,
            String billJson,
            BigDecimal totalLkr,
            String adjustsReceiptId,
            Instant issuedAt,
            String createdBy
    ) {
        this.id = id;
        this.organizationId = organizationId;
        this.receiptNumber = receiptNumber;
        this.receiptSequence = receiptSequence;
        this.stationId = stationId;
        this.transactionId = transactionId;
        this.siteId = siteId;
        this.evseId = evseId;
        this.quoteId = quoteId;
        this.tariffVersionId = tariffVersionId;
        this.currency = currency;
        this.timezone = timezone;
        this.roundingPolicy = roundingPolicy;
        this.lifecycleStatus = lifecycleStatus;
        this.paymentStatus = paymentStatus;
        this.paymentIntentId = paymentIntentId;
        this.componentsJson = componentsJson;
        this.usageJson = usageJson;
        this.billJson = billJson;
        this.totalLkr = totalLkr;
        this.adjustsReceiptId = adjustsReceiptId;
        this.issuedAt = issuedAt;
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getOrganizationId() { return organizationId; }
    public String getReceiptNumber() { return receiptNumber; }
    public long getReceiptSequence() { return receiptSequence; }
    public String getStationId() { return stationId; }
    public String getTransactionId() { return transactionId; }
    public String getSiteId() { return siteId; }
    public Integer getEvseId() { return evseId; }
    public String getQuoteId() { return quoteId; }
    public String getTariffVersionId() { return tariffVersionId; }
    public String getCurrency() { return currency; }
    public String getTimezone() { return timezone; }
    public String getRoundingPolicy() { return roundingPolicy; }
    public String getLifecycleStatus() { return lifecycleStatus; }
    public String getPaymentStatus() { return paymentStatus; }
    public String getPaymentIntentId() { return paymentIntentId; }
    public String getComponentsJson() { return componentsJson; }
    public String getUsageJson() { return usageJson; }
    public String getBillJson() { return billJson; }
    public BigDecimal getTotalLkr() { return totalLkr; }
    public String getAdjustsReceiptId() { return adjustsReceiptId; }
    public Instant getIssuedAt() { return issuedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
}
