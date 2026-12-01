package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "fleet_reimbursement_claims")
public class FleetReimbursementClaimEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "fleet_id", nullable = false, length = 64)
    private String fleetId;

    @Column(name = "policy_id", nullable = false, length = 64)
    private String policyId;

    @Column(name = "driver_subject_id", nullable = false, length = 255)
    private String driverSubjectId;

    @Column(name = "vehicle_id", length = 64)
    private String vehicleId;

    @Column(name = "charging_type", nullable = false, length = 32)
    private String chargingType;

    @Column(name = "evidence_ref", nullable = false, length = 128)
    private String evidenceRef;

    @Column(name = "session_ref", length = 128)
    private String sessionRef;

    @Column(name = "energy_wh", nullable = false)
    private long energyWh;

    @Column(name = "claimed_minor", nullable = false)
    private long claimedMinor;

    @Column(name = "approved_minor")
    private Long approvedMinor;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "review_note", length = 1024)
    private String reviewNote;

    @Column(name = "policy_snapshot", nullable = false)
    private String policySnapshot;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected FleetReimbursementClaimEntity() {
    }

    public FleetReimbursementClaimEntity(
            String id,
            String organizationId,
            String fleetId,
            String policyId,
            String driverSubjectId,
            String vehicleId,
            String chargingType,
            String evidenceRef,
            String sessionRef,
            long energyWh,
            long claimedMinor,
            Long approvedMinor,
            String currency,
            String status,
            String reviewNote,
            String policySnapshot,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.fleetId = Objects.requireNonNull(fleetId, "fleetId");
        this.policyId = Objects.requireNonNull(policyId, "policyId");
        this.driverSubjectId = Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        this.vehicleId = vehicleId;
        this.chargingType = Objects.requireNonNull(chargingType, "chargingType");
        this.evidenceRef = Objects.requireNonNull(evidenceRef, "evidenceRef");
        this.sessionRef = sessionRef;
        this.energyWh = energyWh;
        this.claimedMinor = claimedMinor;
        this.approvedMinor = approvedMinor;
        this.currency = Objects.requireNonNull(currency, "currency");
        this.status = Objects.requireNonNull(status, "status");
        this.reviewNote = reviewNote;
        this.policySnapshot = Objects.requireNonNull(policySnapshot, "policySnapshot");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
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

    public String getPolicyId() {
        return policyId;
    }

    public String getDriverSubjectId() {
        return driverSubjectId;
    }

    public String getVehicleId() {
        return vehicleId;
    }

    public String getChargingType() {
        return chargingType;
    }

    public String getEvidenceRef() {
        return evidenceRef;
    }

    public String getSessionRef() {
        return sessionRef;
    }

    public long getEnergyWh() {
        return energyWh;
    }

    public long getClaimedMinor() {
        return claimedMinor;
    }

    public Long getApprovedMinor() {
        return approvedMinor;
    }

    public String getCurrency() {
        return currency;
    }

    public String getStatus() {
        return status;
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public String getPolicySnapshot() {
        return policySnapshot;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void replaceMutableState(
            Long approvedMinor,
            String status,
            String reviewNote,
            Instant updatedAt
    ) {
        this.approvedMinor = approvedMinor;
        this.status = Objects.requireNonNull(status, "status");
        this.reviewNote = reviewNote;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
