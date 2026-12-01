package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "roaming_cdr_reconcile_records")
public class RoamingCdrReconcileRecordEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "partner_party_id", nullable = false, length = 64)
    private String partnerPartyId;

    @Column(name = "cdr_id", nullable = false, length = 128)
    private String cdrId;

    @Column(name = "tariff_version_id", nullable = false, length = 64)
    private String tariffVersionId;

    @Column(name = "expected_amount_lkr", nullable = false, precision = 14, scale = 2)
    private BigDecimal expectedAmountLkr;

    @Column(name = "partner_amount_lkr", nullable = false, precision = 14, scale = 2)
    private BigDecimal partnerAmountLkr;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "live_settlement_authorized", nullable = false)
    private boolean liveSettlementAuthorized;

    @Column(name = "note", nullable = false)
    private String note;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RoamingCdrReconcileRecordEntity() {
    }

    public RoamingCdrReconcileRecordEntity(
            String id,
            String organizationId,
            String partnerPartyId,
            String cdrId,
            String tariffVersionId,
            BigDecimal expectedAmountLkr,
            BigDecimal partnerAmountLkr,
            String status,
            boolean liveSettlementAuthorized,
            String note,
            int version,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.partnerPartyId = Objects.requireNonNull(partnerPartyId, "partnerPartyId");
        this.cdrId = Objects.requireNonNull(cdrId, "cdrId");
        this.tariffVersionId = Objects.requireNonNull(tariffVersionId, "tariffVersionId");
        this.expectedAmountLkr = Objects.requireNonNull(expectedAmountLkr, "expectedAmountLkr");
        this.partnerAmountLkr = Objects.requireNonNull(partnerAmountLkr, "partnerAmountLkr");
        this.status = Objects.requireNonNull(status, "status");
        this.liveSettlementAuthorized = liveSettlementAuthorized;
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

    public String getPartnerPartyId() {
        return partnerPartyId;
    }

    public String getCdrId() {
        return cdrId;
    }

    public String getTariffVersionId() {
        return tariffVersionId;
    }

    public BigDecimal getExpectedAmountLkr() {
        return expectedAmountLkr;
    }

    public BigDecimal getPartnerAmountLkr() {
        return partnerAmountLkr;
    }

    public String getStatus() {
        return status;
    }

    public boolean isLiveSettlementAuthorized() {
        return liveSettlementAuthorized;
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
            String partnerPartyId,
            String cdrId,
            String tariffVersionId,
            BigDecimal expectedAmountLkr,
            BigDecimal partnerAmountLkr,
            String status,
            boolean liveSettlementAuthorized,
            String note,
            int version,
            Instant updatedAt
    ) {
        this.partnerPartyId = Objects.requireNonNull(partnerPartyId, "partnerPartyId");
        this.cdrId = Objects.requireNonNull(cdrId, "cdrId");
        this.tariffVersionId = Objects.requireNonNull(tariffVersionId, "tariffVersionId");
        this.expectedAmountLkr = Objects.requireNonNull(expectedAmountLkr, "expectedAmountLkr");
        this.partnerAmountLkr = Objects.requireNonNull(partnerAmountLkr, "partnerAmountLkr");
        this.status = Objects.requireNonNull(status, "status");
        this.liveSettlementAuthorized = liveSettlementAuthorized;
        this.note = Objects.requireNonNull(note, "note");
        this.version = version;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
