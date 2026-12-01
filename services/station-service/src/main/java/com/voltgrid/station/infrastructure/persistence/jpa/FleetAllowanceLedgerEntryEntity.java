package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "fleet_allowance_ledger")
public class FleetAllowanceLedgerEntryEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "fleet_id", nullable = false, length = 64)
    private String fleetId;

    @Column(name = "rule_id", nullable = false, length = 64)
    private String ruleId;

    @Column(name = "operation", nullable = false, length = 32)
    private String operation;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(name = "operation_ref", nullable = false, length = 128)
    private String operationRef;

    @Column(name = "session_ref", length = 128)
    private String sessionRef;

    @Column(name = "actor_id", nullable = false, length = 255)
    private String actorId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected FleetAllowanceLedgerEntryEntity() {
    }

    public FleetAllowanceLedgerEntryEntity(
            String id,
            String organizationId,
            String fleetId,
            String ruleId,
            String operation,
            long amountMinor,
            String operationRef,
            String sessionRef,
            String actorId,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.fleetId = Objects.requireNonNull(fleetId, "fleetId");
        this.ruleId = Objects.requireNonNull(ruleId, "ruleId");
        this.operation = Objects.requireNonNull(operation, "operation");
        this.amountMinor = amountMinor;
        this.operationRef = Objects.requireNonNull(operationRef, "operationRef");
        this.sessionRef = sessionRef;
        this.actorId = Objects.requireNonNull(actorId, "actorId");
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

    public String getRuleId() {
        return ruleId;
    }

    public String getOperation() {
        return operation;
    }

    public long getAmountMinor() {
        return amountMinor;
    }

    public String getOperationRef() {
        return operationRef;
    }

    public String getSessionRef() {
        return sessionRef;
    }

    public String getActorId() {
        return actorId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
