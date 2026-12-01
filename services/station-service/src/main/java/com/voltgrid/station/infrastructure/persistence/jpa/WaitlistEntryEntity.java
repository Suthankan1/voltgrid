package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "waitlist_entries")
public class WaitlistEntryEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "driver_subject_id", nullable = false, length = 255)
    private String driverSubjectId;

    @Column(name = "station_id", nullable = false, length = 255)
    private String stationId;

    @Column(name = "evse_id", nullable = false)
    private int evseId;

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "eta_seconds")
    private Integer etaSeconds;

    @Column(name = "eta_sample_size", nullable = false)
    private int etaSampleSize;

    @Column(name = "eta_uncertain", nullable = false)
    private boolean etaUncertain;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected WaitlistEntryEntity() {
    }

    public WaitlistEntryEntity(
            String id,
            String organizationId,
            String driverSubjectId,
            String stationId,
            int evseId,
            int position,
            String status,
            Instant expiresAt,
            Integer etaSeconds,
            int etaSampleSize,
            boolean etaUncertain,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.driverSubjectId = Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        this.stationId = Objects.requireNonNull(stationId, "stationId");
        this.evseId = evseId;
        this.position = position;
        this.status = Objects.requireNonNull(status, "status");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        this.etaSeconds = etaSeconds;
        this.etaSampleSize = etaSampleSize;
        this.etaUncertain = etaUncertain;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getDriverSubjectId() {
        return driverSubjectId;
    }

    public String getStationId() {
        return stationId;
    }

    public int getEvseId() {
        return evseId;
    }

    public int getPosition() {
        return position;
    }

    public String getStatus() {
        return status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Integer getEtaSeconds() {
        return etaSeconds;
    }

    public int getEtaSampleSize() {
        return etaSampleSize;
    }

    public boolean isEtaUncertain() {
        return etaUncertain;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void replaceState(
            int position,
            String status,
            Instant expiresAt,
            Integer etaSeconds,
            int etaSampleSize,
            boolean etaUncertain,
            Instant updatedAt
    ) {
        this.position = position;
        this.status = Objects.requireNonNull(status, "status");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        this.etaSeconds = etaSeconds;
        this.etaSampleSize = etaSampleSize;
        this.etaUncertain = etaUncertain;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
