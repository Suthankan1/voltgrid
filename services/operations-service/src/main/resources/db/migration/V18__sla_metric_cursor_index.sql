CREATE INDEX idx_sla_metrics_org_computed_id
    ON sla_metric_snapshots (organization_id, computed_at ASC, id ASC);
