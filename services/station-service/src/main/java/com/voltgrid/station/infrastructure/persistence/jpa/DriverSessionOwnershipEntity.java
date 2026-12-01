package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "driver_session_ownership")
public class DriverSessionOwnershipEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "driver_subject_id", nullable = false, length = 255)
    private String driverSubjectId;

    @Column(name = "station_id", nullable = false, length = 255)
    private String stationId;

    @Column(name = "transaction_id", nullable = false, length = 255)
    private String transactionId;

    @Column(name = "linked_at", nullable = false)
    private Instant linkedAt;

    @Column(name = "linkage_source", nullable = false, length = 64)
    private String linkageSource;

    @Column(name = "authorization_token_fingerprint", length = 128)
    private String authorizationTokenFingerprint;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected DriverSessionOwnershipEntity() {
    }

    public DriverSessionOwnershipEntity(
            String id,
            String organizationId,
            String driverSubjectId,
            String stationId,
            String transactionId,
            Instant linkedAt,
            String linkageSource,
            String authorizationTokenFingerprint,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.driverSubjectId = Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        this.stationId = Objects.requireNonNull(stationId, "stationId");
        this.transactionId = Objects.requireNonNull(transactionId, "transactionId");
        this.linkedAt = Objects.requireNonNull(linkedAt, "linkedAt");
        this.linkageSource = Objects.requireNonNull(linkageSource, "linkageSource");
        this.authorizationTokenFingerprint = authorizationTokenFingerprint;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String getId() { return id; }
    public String getOrganizationId() { return organizationId; }
    public String getDriverSubjectId() { return driverSubjectId; }
    public String getStationId() { return stationId; }
    public String getTransactionId() { return transactionId; }
    public Instant getLinkedAt() { return linkedAt; }
    public String getLinkageSource() { return linkageSource; }
    public String getAuthorizationTokenFingerprint() { return authorizationTokenFingerprint; }
    public Instant getCreatedAt() { return createdAt; }
}
