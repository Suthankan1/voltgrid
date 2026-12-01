package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "fleet_allowance_rules")
public class FleetAllowanceRuleEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "fleet_id", nullable = false, length = 64)
    private String fleetId;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "period_timezone", nullable = false, length = 64)
    private String periodTimezone;

    @Column(name = "period_start", nullable = false)
    private Instant periodStart;

    @Column(name = "period_end", nullable = false)
    private Instant periodEnd;

    @Column(name = "budget_minor", nullable = false)
    private long budgetMinor;

    @Column(name = "scope_type", nullable = false, length = 32)
    private String scopeType;

    @Column(name = "scope_id", length = 255)
    private String scopeId;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected FleetAllowanceRuleEntity() {
    }

    public FleetAllowanceRuleEntity(
            String id,
            String organizationId,
            String fleetId,
            int version,
            String currency,
            String periodTimezone,
            Instant periodStart,
            Instant periodEnd,
            long budgetMinor,
            String scopeType,
            String scopeId,
            String status,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.fleetId = Objects.requireNonNull(fleetId, "fleetId");
        this.version = version;
        this.currency = Objects.requireNonNull(currency, "currency");
        this.periodTimezone = Objects.requireNonNull(periodTimezone, "periodTimezone");
        this.periodStart = Objects.requireNonNull(periodStart, "periodStart");
        this.periodEnd = Objects.requireNonNull(periodEnd, "periodEnd");
        this.budgetMinor = budgetMinor;
        this.scopeType = Objects.requireNonNull(scopeType, "scopeType");
        this.scopeId = scopeId;
        this.status = Objects.requireNonNull(status, "status");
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

    public String getCurrency() {
        return currency;
    }

    public String getPeriodTimezone() {
        return periodTimezone;
    }

    public Instant getPeriodStart() {
        return periodStart;
    }

    public Instant getPeriodEnd() {
        return periodEnd;
    }

    public long getBudgetMinor() {
        return budgetMinor;
    }

    public String getScopeType() {
        return scopeType;
    }

    public String getScopeId() {
        return scopeId;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void replaceMutableState(
            Instant periodStart,
            Instant periodEnd,
            long budgetMinor,
            String status
    ) {
        this.periodStart = Objects.requireNonNull(periodStart, "periodStart");
        this.periodEnd = Objects.requireNonNull(periodEnd, "periodEnd");
        this.budgetMinor = budgetMinor;
        this.status = Objects.requireNonNull(status, "status");
    }
}
