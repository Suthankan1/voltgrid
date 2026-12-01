-- OPS-06: rule-based anomaly alerts in shadow mode.
-- Automated equipment shutdown stays DISABLED; human review required.

CREATE TABLE maintenance_anomaly_alerts (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL,
    station_id VARCHAR(255) NOT NULL,
    evse_id INT,
    rule_code VARCHAR(64) NOT NULL,
    severity VARCHAR(32) NOT NULL,
    evidence TEXT NOT NULL,
    sample_size INT NOT NULL DEFAULT 0,
    mode VARCHAR(32) NOT NULL DEFAULT 'SHADOW',
    review_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reviewed_at TIMESTAMPTZ,
    CONSTRAINT chk_anomaly_rule CHECK (length(trim(rule_code)) > 0),
    CONSTRAINT chk_anomaly_evidence CHECK (length(trim(evidence)) > 0),
    CONSTRAINT chk_anomaly_sample CHECK (sample_size >= 0),
    CONSTRAINT chk_anomaly_severity CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT chk_anomaly_mode CHECK (mode IN ('SHADOW')),
    CONSTRAINT chk_anomaly_review CHECK (review_status IN ('PENDING', 'CONFIRMED', 'REJECTED_FP', 'DISMISSED'))
);

CREATE INDEX idx_anomaly_org ON maintenance_anomaly_alerts (organization_id, created_at DESC);
CREATE INDEX idx_anomaly_station ON maintenance_anomaly_alerts (station_id, review_status);

COMMENT ON TABLE maintenance_anomaly_alerts IS
    'OPS-06 shadow-mode anomaly alerts; no automated shutdown.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_operations_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE maintenance_anomaly_alerts TO voltgrid_operations_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE maintenance_anomaly_alerts FROM voltgrid_operations_runtime;
    END IF;
END
$$;
