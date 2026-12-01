package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "fleet_reimbursement_policies")
public class FleetReimbursementPolicyEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "fleet_id", nullable = false, length = 64)
    private String fleetId;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "charging_type", nullable = false, length = 32)
    private String chargingType;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "rate_minor_per_kwh", nullable = false)
    private long rateMinorPerKwh;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom;

    @Column(name = "effective_to")
    private Instant effectiveTo;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected FleetReimbursementPolicyEntity() {
    }

    public FleetReimbursementPolicyEntity(
            String id,
            String organizationId,
            String fleetId,
            int version,
            String chargingType,
            String currency,
            long rateMinorPerKwh,
            String status,
            Instant effectiveFrom,
            Instant effectiveTo,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.fleetId = Objects.requireNonNull(fleetId, "fleetId");
        this.version = version;
        this.chargingType = Objects.requireNonNull(chargingType, "chargingType");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.rateMinorPerKwh = rateMinorPerKwh;
        this.status = Objects.requireNonNull(status, "status");
        this.effectiveFrom = Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        this.effectiveTo = effectiveTo;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getFleetId() {
        return fleetId;
    }

    public int getVersion() {
        return version;
    }

    public String getChargingType() {
        return chargingType;
    }

    public String getCurrency() {
        return currency;
    }

    public long getRateMinorPerKwh() {
        return rateMinorPerKwh;
    }

    public String getStatus() {
        return status;
    }

    public Instant getEffectiveFrom() {
        return effectiveFrom;
    }

    public Instant getEffectiveTo() {
        return effectiveTo;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void replaceMutableState(String status, Instant effectiveTo) {
        this.status = Objects.requireNonNull(status, "status");
        this.effectiveTo = effectiveTo;
    }
}
