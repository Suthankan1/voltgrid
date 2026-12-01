-- ADM-04: versioned fraud/risk rules and manual review queue.
-- No automatic adverse decisions; flags are explainable and redacted.

CREATE TABLE fraud_risk_rules (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL,
    rule_key VARCHAR(64) NOT NULL,
    version INT NOT NULL,
    signal_type VARCHAR(64) NOT NULL,
    explanation_template VARCHAR(512) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_fraud_rule_version CHECK (version >= 1),
    CONSTRAINT chk_fraud_rule_key CHECK (length(trim(rule_key)) > 0),
    CONSTRAINT chk_fraud_signal_type CHECK (signal_type IN (
        'DUPLICATE_START',
        'DUPLICATE_PAYMENT',
        'SUSPICIOUS_TOKEN',
        'REFUND_ABUSE',
        'ABNORMAL_USAGE'
    )),
    CONSTRAINT chk_fraud_rule_status CHECK (status IN ('ACTIVE', 'DISABLED')),
    CONSTRAINT uq_fraud_rule_version UNIQUE (organization_id, rule_key, version)
);

CREATE TABLE fraud_risk_flags (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL,
    rule_id VARCHAR(64) NOT NULL REFERENCES fraud_risk_rules(id),
    signal_type VARCHAR(64) NOT NULL,
    subject_type VARCHAR(32) NOT NULL,
    subject_id VARCHAR(255) NOT NULL,
    operation_ref VARCHAR(128) NOT NULL,
    explanation VARCHAR(1024) NOT NULL,
    evidence_redacted TEXT NOT NULL,
    review_status VARCHAR(32) NOT NULL DEFAULT 'QUEUED',
    reviewer_user_id VARCHAR(255),
    review_decision VARCHAR(32),
    review_note VARCHAR(1024),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reviewed_at TIMESTAMPTZ,
    CONSTRAINT chk_fraud_flag_subject_type CHECK (subject_type IN ('DRIVER', 'TOKEN', 'SESSION', 'PAYMENT')),
    CONSTRAINT chk_fraud_flag_review_status CHECK (review_status IN ('QUEUED', 'IN_REVIEW', 'CLEARED', 'CONFIRMED', 'APPEALED')),
    CONSTRAINT chk_fraud_flag_decision
        CHECK (review_decision IS NULL OR review_decision IN ('CLEARED', 'CONFIRMED', 'NEEDS_MORE_INFO')),
    CONSTRAINT uq_fraud_flag_operation UNIQUE (organization_id, operation_ref)
);

CREATE INDEX idx_fraud_flags_queue
    ON fraud_risk_flags (organization_id, review_status, created_at);

COMMENT ON TABLE fraud_risk_rules IS 'ADM-04 versioned explainable fraud/risk rules.';
COMMENT ON TABLE fraud_risk_flags IS
    'ADM-04 review queue flags; no automatic adverse action from this table alone.';
