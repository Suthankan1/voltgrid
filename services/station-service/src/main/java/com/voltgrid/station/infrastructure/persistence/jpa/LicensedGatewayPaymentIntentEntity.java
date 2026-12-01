package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "licensed_gateway_payment_intents")
public class LicensedGatewayPaymentIntentEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "session_or_order_id", nullable = false, length = 128)
    private String sessionOrOrderId;

    @Column(name = "payment_option", nullable = false, length = 64)
    private String paymentOption;

    @Column(name = "amount_lkr", nullable = false, precision = 14, scale = 2)
    private BigDecimal amountLkr;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "provider_reference", length = 128)
    private String providerReference;

    @Column(name = "callback_nonce", length = 128)
    private String callbackNonce;

    @Column(name = "live_capture_authorized", nullable = false)
    private boolean liveCaptureAuthorized;

    @Column(name = "disclosure_note", nullable = false)
    private String disclosureNote;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected LicensedGatewayPaymentIntentEntity() {
    }

    public LicensedGatewayPaymentIntentEntity(
            String id,
            String organizationId,
            String idempotencyKey,
            String sessionOrOrderId,
            String paymentOption,
            BigDecimal amountLkr,
            String currencyCode,
            Instant expiresAt,
            String status,
            String providerReference,
            String callbackNonce,
            boolean liveCaptureAuthorized,
            String disclosureNote,
            int version,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.sessionOrOrderId = Objects.requireNonNull(sessionOrOrderId, "sessionOrOrderId");
        this.paymentOption = Objects.requireNonNull(paymentOption, "paymentOption");
        this.amountLkr = Objects.requireNonNull(amountLkr, "amountLkr");
        this.currencyCode = Objects.requireNonNull(currencyCode, "currencyCode");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        this.status = Objects.requireNonNull(status, "status");
        this.providerReference = providerReference;
        this.callbackNonce = callbackNonce;
        this.liveCaptureAuthorized = liveCaptureAuthorized;
        this.disclosureNote = Objects.requireNonNull(disclosureNote, "disclosureNote");
        this.version = version;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public String getId() { return id; }
    public String getOrganizationId() { return organizationId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getSessionOrOrderId() { return sessionOrOrderId; }
    public String getPaymentOption() { return paymentOption; }
    public BigDecimal getAmountLkr() { return amountLkr; }
    public String getCurrencyCode() { return currencyCode; }
    public Instant getExpiresAt() { return expiresAt; }
    public String getStatus() { return status; }
    public String getProviderReference() { return providerReference; }
    public String getCallbackNonce() { return callbackNonce; }
    public boolean isLiveCaptureAuthorized() { return liveCaptureAuthorized; }
    public String getDisclosureNote() { return disclosureNote; }
    public int getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void replaceFrom(
            String status,
            String providerReference,
            String callbackNonce,
            int version,
            Instant updatedAt
    ) {
        this.status = Objects.requireNonNull(status, "status");
        this.providerReference = providerReference;
        this.callbackNonce = callbackNonce;
        this.version = version;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
