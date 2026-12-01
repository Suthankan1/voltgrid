package com.voltgrid.authorization.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "authorization_token_audit_events")
public class AuthorizationTokenAuditEventEntity {

    @Id
    private UUID id;

    @Column(name = "token_id", nullable = false)
    private UUID tokenId;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "actor_id", nullable = false, length = 128)
    private String actorId;

    @Column(name = "action", nullable = false, length = 32)
    private String action;

    @Column(name = "token_fingerprint", nullable = false, length = 64)
    private String tokenFingerprint;

    @Column(name = "detail", length = 512)
    private String detail;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AuthorizationTokenAuditEventEntity() {
    }

    public AuthorizationTokenAuditEventEntity(
            UUID id,
            UUID tokenId,
            String organizationId,
            String actorId,
            String action,
            String tokenFingerprint,
            String detail,
            Instant createdAt
    ) {
        this.id = id;
        this.tokenId = tokenId;
        this.organizationId = organizationId;
        this.actorId = actorId;
        this.action = action;
        this.tokenFingerprint = tokenFingerprint;
        this.detail = detail;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTokenId() {
        return tokenId;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getActorId() {
        return actorId;
    }

    public String getAction() {
        return action;
    }

    public String getTokenFingerprint() {
        return tokenFingerprint;
    }

    public String getDetail() {
        return detail;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
