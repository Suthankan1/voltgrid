package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "wallet_accounts")
public class WalletAccountEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "owner_subject_id", nullable = false, length = 128)
    private String ownerSubjectId;

    @Column(name = "available_balance_lkr", nullable = false, precision = 14, scale = 2)
    private BigDecimal availableBalanceLkr;

    @Column(name = "held_balance_lkr", nullable = false, precision = 14, scale = 2)
    private BigDecimal heldBalanceLkr;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "live_money_movement_authorized", nullable = false)
    private boolean liveMoneyMovementAuthorized;

    @Column(name = "note", nullable = false)
    private String note;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected WalletAccountEntity() {
    }

    public WalletAccountEntity(
            String id,
            String organizationId,
            String ownerSubjectId,
            BigDecimal availableBalanceLkr,
            BigDecimal heldBalanceLkr,
            String status,
            boolean liveMoneyMovementAuthorized,
            String note,
            int version,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.ownerSubjectId = Objects.requireNonNull(ownerSubjectId, "ownerSubjectId");
        this.availableBalanceLkr = Objects.requireNonNull(availableBalanceLkr, "availableBalanceLkr");
        this.heldBalanceLkr = Objects.requireNonNull(heldBalanceLkr, "heldBalanceLkr");
        this.status = Objects.requireNonNull(status, "status");
        this.liveMoneyMovementAuthorized = liveMoneyMovementAuthorized;
        this.note = Objects.requireNonNull(note, "note");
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

    public String getOwnerSubjectId() {
        return ownerSubjectId;
    }

    public BigDecimal getAvailableBalanceLkr() {
        return availableBalanceLkr;
    }

    public BigDecimal getHeldBalanceLkr() {
        return heldBalanceLkr;
    }

    public String getStatus() {
        return status;
    }

    public boolean isLiveMoneyMovementAuthorized() {
        return liveMoneyMovementAuthorized;
    }

    public String getNote() {
        return note;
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
            BigDecimal availableBalanceLkr,
            BigDecimal heldBalanceLkr,
            String status,
            boolean liveMoneyMovementAuthorized,
            String note,
            int version,
            Instant updatedAt
    ) {
        this.availableBalanceLkr = Objects.requireNonNull(availableBalanceLkr, "availableBalanceLkr");
        this.heldBalanceLkr = Objects.requireNonNull(heldBalanceLkr, "heldBalanceLkr");
        this.status = Objects.requireNonNull(status, "status");
        this.liveMoneyMovementAuthorized = liveMoneyMovementAuthorized;
        this.note = Objects.requireNonNull(note, "note");
        this.version = version;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
