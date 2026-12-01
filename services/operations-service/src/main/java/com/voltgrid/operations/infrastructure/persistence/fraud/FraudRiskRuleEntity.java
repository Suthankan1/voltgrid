package com.voltgrid.operations.infrastructure.persistence.fraud;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "fraud_risk_rules")
public class FraudRiskRuleEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "rule_key", nullable = false, length = 64)
    private String ruleKey;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "signal_type", nullable = false, length = 64)
    private String signalType;

    @Column(name = "explanation_template", nullable = false, length = 512)
    private String explanationTemplate;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected FraudRiskRuleEntity() {
    }

    public FraudRiskRuleEntity(
            String id,
            String organizationId,
            String ruleKey,
            int version,
            String signalType,
            String explanationTemplate,
            String status,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.ruleKey = Objects.requireNonNull(ruleKey, "ruleKey");
        this.version = version;
        this.signalType = Objects.requireNonNull(signalType, "signalType");
        this.explanationTemplate = Objects.requireNonNull(explanationTemplate, "explanationTemplate");
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getRuleKey() {
        return ruleKey;
    }

    public int getVersion() {
        return version;
    }

    public String getSignalType() {
        return signalType;
    }

    public String getExplanationTemplate() {
        return explanationTemplate;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void replaceState(
            String signalType,
            String explanationTemplate,
            String status
    ) {
        this.signalType = Objects.requireNonNull(signalType, "signalType");
        this.explanationTemplate = Objects.requireNonNull(explanationTemplate, "explanationTemplate");
        this.status = Objects.requireNonNull(status, "status");
    }
}
