package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "lankaqr_payment_intents")
public class LankaQrPaymentIntentEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "order_reference", nullable = false, length = 128)
    private String orderReference;

    @Column(name = "session_or_order_id", nullable = false, length = 128)
    private String sessionOrOrderId;

    @Column(name = "amount_lkr", nullable = false, precision = 14, scale = 2)
    private BigDecimal amountLkr;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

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

    protected LankaQrPaymentIntentEntity() {
    }

    public LankaQrPaymentIntentEntity(
            String id,
            String organizationId,
            String orderReference,
            String sessionOrOrderId,
            BigDecimal amountLkr,
            Instant expiresAt,
            String status,
            boolean liveCaptureAuthorized,
            String disclosureNote,
            int version,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.orderReference = Objects.requireNonNull(orderReference, "orderReference");
        this.sessionOrOrderId = Objects.requireNonNull(sessionOrOrderId, "sessionOrOrderId");
        this.amountLkr = Objects.requireNonNull(amountLkr, "amountLkr");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        this.status = Objects.requireNonNull(status, "status");
        this.liveCaptureAuthorized = liveCaptureAuthorized;
        this.disclosureNote = Objects.requireNonNull(disclosureNote, "disclosureNote");
        this.version = version;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getOrderReference() {
        return orderReference;
    }

    public String getSessionOrOrderId() {
        return sessionOrOrderId;
    }

    public BigDecimal getAmountLkr() {
        return amountLkr;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public String getStatus() {
        return status;
    }

    public boolean isLiveCaptureAuthorized() {
        return liveCaptureAuthorized;
    }

    public String getDisclosureNote() {
        return disclosureNote;
    }

    public int getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void replaceMutableState(
            String sessionOrOrderId,
            BigDecimal amountLkr,
            Instant expiresAt,
            String status,
            boolean liveCaptureAuthorized,
            String disclosureNote,
            int version,
            Instant updatedAt
    ) {
        this.sessionOrOrderId = Objects.requireNonNull(sessionOrOrderId, "sessionOrOrderId");
        this.amountLkr = Objects.requireNonNull(amountLkr, "amountLkr");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        this.status = Objects.requireNonNull(status, "status");
        this.liveCaptureAuthorized = liveCaptureAuthorized;
        this.disclosureNote = Objects.requireNonNull(disclosureNote, "disclosureNote");
        this.version = version;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
