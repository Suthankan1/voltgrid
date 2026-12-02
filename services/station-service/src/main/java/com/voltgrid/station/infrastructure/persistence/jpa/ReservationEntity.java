package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "reservations")
public class ReservationEntity {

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

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Version
    @Column(name = "row_version", nullable = false)
    private long rowVersion;

    @Column(name = "window_start", nullable = false)
    private Instant windowStart;

    @Column(name = "window_end", nullable = false)
    private Instant windowEnd;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "fee_disclosure", nullable = false)
    private String feeDisclosure;

    @Column(name = "cancellation_reason", length = 512)
    private String cancellationReason;

    @Column(name = "capability_ok", nullable = false)
    private boolean capabilityOk;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ReservationEntity() {
    }

    public ReservationEntity(
            String id,
            String organizationId,
            String driverSubjectId,
            String stationId,
            int evseId,
            String status,
            Instant windowStart,
            Instant windowEnd,
            Instant expiresAt,
            String idempotencyKey,
            String feeDisclosure,
            String cancellationReason,
            boolean capabilityOk,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.driverSubjectId = Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        this.stationId = Objects.requireNonNull(stationId, "stationId");
        this.evseId = evseId;
        this.status = Objects.requireNonNull(status, "status");
        this.windowStart = Objects.requireNonNull(windowStart, "windowStart");
        this.windowEnd = Objects.requireNonNull(windowEnd, "windowEnd");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.feeDisclosure = Objects.requireNonNull(feeDisclosure, "feeDisclosure");
        this.cancellationReason = cancellationReason;
        this.capabilityOk = capabilityOk;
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

    public String getStatus() {
        return status;
    }

    public long getRowVersion() {
        return rowVersion;
    }

    public Instant getWindowStart() {
        return windowStart;
    }

    public Instant getWindowEnd() {
        return windowEnd;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getFeeDisclosure() {
        return feeDisclosure;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public boolean isCapabilityOk() {
        return capabilityOk;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void replaceMutableState(
            String status,
            Instant expiresAt,
            String cancellationReason,
            Instant updatedAt
    ) {
        this.status = Objects.requireNonNull(status, "status");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        this.cancellationReason = cancellationReason;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
