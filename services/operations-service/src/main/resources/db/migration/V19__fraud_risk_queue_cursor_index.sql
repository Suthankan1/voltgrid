CREATE INDEX idx_fraud_queued_org_created_id
    ON fraud_risk_flags (organization_id, created_at ASC, id ASC)
    WHERE review_status = 'QUEUED';
