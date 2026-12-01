package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "promotion_rules")
public class PromotionRuleEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "site_id", length = 64)
    private String siteId;

    @Column(name = "kind", nullable = false, length = 32)
    private String kind;

    @Column(name = "disclosure_text", nullable = false)
    private String disclosureText;

    @Column(name = "percent_off", precision = 5, scale = 2)
    private BigDecimal percentOff;

    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom;

    @Column(name = "effective_to")
    private Instant effectiveTo;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "live_application_authorized", nullable = false)
    private boolean liveApplicationAuthorized;

    @Column(name = "note", nullable = false)
    private String note;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PromotionRuleEntity() {
    }

    public PromotionRuleEntity(
            String id,
            String organizationId,
            String siteId,
            String kind,
            String disclosureText,
            BigDecimal percentOff,
            Instant effectiveFrom,
            Instant effectiveTo,
            String status,
            boolean liveApplicationAuthorized,
            String note,
            int version,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.siteId = siteId;
        this.kind = Objects.requireNonNull(kind, "kind");
        this.disclosureText = Objects.requireNonNull(disclosureText, "disclosureText");
        this.percentOff = percentOff;
        this.effectiveFrom = Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        this.effectiveTo = effectiveTo;
        this.status = Objects.requireNonNull(status, "status");
        this.liveApplicationAuthorized = liveApplicationAuthorized;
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

    public String getSiteId() {
        return siteId;
    }

    public String getKind() {
        return kind;
    }

    public String getDisclosureText() {
        return disclosureText;
    }

    public BigDecimal getPercentOff() {
        return percentOff;
    }

    public Instant getEffectiveFrom() {
        return effectiveFrom;
    }

    public Instant getEffectiveTo() {
        return effectiveTo;
    }

    public String getStatus() {
        return status;
    }

    public boolean isLiveApplicationAuthorized() {
        return liveApplicationAuthorized;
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
            String siteId,
            String kind,
            String disclosureText,
            BigDecimal percentOff,
            Instant effectiveFrom,
            Instant effectiveTo,
            String status,
            boolean liveApplicationAuthorized,
            String note,
            int version,
            Instant updatedAt
    ) {
        this.siteId = siteId;
        this.kind = Objects.requireNonNull(kind, "kind");
        this.disclosureText = Objects.requireNonNull(disclosureText, "disclosureText");
        this.percentOff = percentOff;
        this.effectiveFrom = Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        this.effectiveTo = effectiveTo;
        this.status = Objects.requireNonNull(status, "status");
        this.liveApplicationAuthorized = liveApplicationAuthorized;
        this.note = Objects.requireNonNull(note, "note");
        this.version = version;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
