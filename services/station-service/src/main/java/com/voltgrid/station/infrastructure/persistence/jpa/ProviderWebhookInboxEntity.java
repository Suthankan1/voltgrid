package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "provider_webhook_inbox")
public class ProviderWebhookInboxEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private String id;

    @Column(name = "organization_id", nullable = false, updatable = false)
    private String organizationId;

    @Column(name = "provider_code", nullable = false, updatable = false)
    private String providerCode;

    @Column(name = "provider_event_id", nullable = false, updatable = false)
    private String providerEventId;

    @Column(name = "event_type", nullable = false, updatable = false)
    private String eventType;

    @Column(name = "payload_hash", nullable = false, updatable = false)
    private String payloadHash;

    @Column(name = "signature_valid", nullable = false, updatable = false)
    private boolean signatureValid;

    @Column(name = "processing_status", nullable = false)
    private String processingStatus;

    @Column(name = "amount_lkr", updatable = false)
    private BigDecimal amountLkr;

    @Column(name = "currency", updatable = false)
    private String currency;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt = Instant.now();

    @Column(name = "processed_at")
    private Instant processedAt;

    protected ProviderWebhookInboxEntity() {}

    public ProviderWebhookInboxEntity(
            String id,
            String organizationId,
            String providerCode,
            String providerEventId,
            String eventType,
            String payloadHash,
            boolean signatureValid,
            String processingStatus,
            BigDecimal amountLkr,
            String currency
    ) {
        this.id = id;
        this.organizationId = organizationId;
        this.providerCode = providerCode;
        this.providerEventId = providerEventId;
        this.eventType = eventType;
        this.payloadHash = payloadHash;
        this.signatureValid = signatureValid;
        this.processingStatus = processingStatus;
        this.amountLkr = amountLkr;
        this.currency = currency;
        this.receivedAt = Instant.now();
    }

    public String getId() { return id; }
    public String getOrganizationId() { return organizationId; }
    public String getProviderCode() { return providerCode; }
    public String getProviderEventId() { return providerEventId; }
    public String getEventType() { return eventType; }
    public String getPayloadHash() { return payloadHash; }
    public boolean isSignatureValid() { return signatureValid; }
    public String getProcessingStatus() { return processingStatus; }
    public BigDecimal getAmountLkr() { return amountLkr; }
    public String getCurrency() { return currency; }
    public Instant getReceivedAt() { return receivedAt; }
    public Instant getProcessedAt() { return processedAt; }

    public void markProcessed(Instant at) {
        this.processingStatus = "PROCESSED";
        this.processedAt = at;
    }

    public void markNeedsReconcile(Instant at) {
        this.processingStatus = "NEEDS_RECONCILE";
        this.processedAt = at;
    }

    public void markRejected(Instant at) {
        this.processingStatus = "REJECTED";
        this.processedAt = at;
    }
}
