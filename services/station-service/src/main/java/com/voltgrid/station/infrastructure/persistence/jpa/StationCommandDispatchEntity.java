package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "station_command_dispatches")
public class StationCommandDispatchEntity {

    @Id
    @Column(name = "command_id")
    private UUID commandId;

    @Column(name = "station_id", nullable = false)
    private String stationId;

    @Column(name = "message_id", nullable = false, length = 64)
    private String messageId;

    @Column(name = "action", nullable = false, length = 64)
    private String action;

    @Column(name = "sealed_payload", nullable = false, columnDefinition = "TEXT")
    private String sealedPayload;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "claim_owner", length = 64)
    private String claimOwner;

    @Column(name = "claimed_at")
    private Instant claimedAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "last_error", length = 128)
    private String lastError;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected StationCommandDispatchEntity() {}

    public StationCommandDispatchEntity(
            UUID commandId,
            String stationId,
            String messageId,
            String action,
            String sealedPayload,
            Instant createdAt
    ) {
        this.commandId = commandId;
        this.stationId = stationId;
        this.messageId = messageId;
        this.action = action;
        this.sealedPayload = sealedPayload;
        this.createdAt = createdAt;
    }

    public UUID getCommandId() {
        return commandId;
    }

    public String getStationId() {
        return stationId;
    }

    public String getMessageId() {
        return messageId;
    }

    public String getAction() {
        return action;
    }

    public String getSealedPayload() {
        return sealedPayload;
    }

    public void setSealedPayload(String sealedPayload) {
        this.sealedPayload = sealedPayload;
    }

    public int getAttempts() {
        return attempts;
    }

    public void setAttempts(int attempts) {
        this.attempts = attempts;
    }

    public String getClaimOwner() {
        return claimOwner;
    }

    public void setClaimOwner(String claimOwner) {
        this.claimOwner = claimOwner;
    }

    public Instant getClaimedAt() {
        return claimedAt;
    }

    public void setClaimedAt(Instant claimedAt) {
        this.claimedAt = claimedAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
