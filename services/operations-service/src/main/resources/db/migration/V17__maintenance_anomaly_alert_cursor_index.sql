CREATE INDEX idx_anomaly_org_created_id
    ON maintenance_anomaly_alerts (organization_id, created_at ASC, id ASC);
