package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "reconciliation_discrepancies")
public class ReconciliationDiscrepancyEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private String id;

    @Column(name = "organization_id", nullable = false, updatable = false)
    private String organizationId;

    @Column(name = "discrepancy_type", nullable = false, updatable = false)
    private String discrepancyType;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "currency", nullable = false, updatable = false)
    private String currency;

    @Column(name = "expected_amount_lkr", updatable = false)
    private BigDecimal expectedAmountLkr;

    @Column(name = "observed_amount_lkr", updatable = false)
    private BigDecimal observedAmountLkr;

    @Column(name = "station_id", updatable = false)
    private String stationId;

    @Column(name = "transaction_id", updatable = false)
    private String transactionId;

    @Column(name = "receipt_id", updatable = false)
    private String receiptId;

    @Column(name = "provider_event_id", updatable = false)
    private String providerEventId;

    @Column(name = "details", nullable = false, updatable = false)
    private String details;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected ReconciliationDiscrepancyEntity() {}

    public ReconciliationDiscrepancyEntity(
            String id,
            String organizationId,
            String discrepancyType,
            String status,
            String currency,
            BigDecimal expectedAmountLkr,
            BigDecimal observedAmountLkr,
            String stationId,
            String transactionId,
            String receiptId,
            String providerEventId,
            String details
    ) {
        this.id = id;
        this.organizationId = organizationId;
        this.discrepancyType = discrepancyType;
        this.status = status;
        this.currency = currency;
        this.expectedAmountLkr = expectedAmountLkr;
        this.observedAmountLkr = observedAmountLkr;
        this.stationId = stationId;
        this.transactionId = transactionId;
        this.receiptId = receiptId;
        this.providerEventId = providerEventId;
        this.details = details;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getOrganizationId() { return organizationId; }
    public String getDiscrepancyType() { return discrepancyType; }
    public String getStatus() { return status; }
    public String getCurrency() { return currency; }
    public BigDecimal getExpectedAmountLkr() { return expectedAmountLkr; }
    public BigDecimal getObservedAmountLkr() { return observedAmountLkr; }
    public String getStationId() { return stationId; }
    public String getTransactionId() { return transactionId; }
    public String getReceiptId() { return receiptId; }
    public String getProviderEventId() { return providerEventId; }
    public String getDetails() { return details; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getResolvedAt() { return resolvedAt; }
}
