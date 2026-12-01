-- OPS-04: SLA/reliability metric observation windows and aggregates.
-- Zero denominators stay NULL (not 100%); public uptime claims stay DISABLED.

CREATE TABLE sla_observation_windows (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL,
    scope_type VARCHAR(32) NOT NULL,
    scope_id VARCHAR(255),
    window_start TIMESTAMPTZ NOT NULL,
    window_end TIMESTAMPTZ NOT NULL,
    timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Colombo',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_sla_scope_type CHECK (scope_type IN ('TENANT', 'SITE', 'EVSE')),
    CONSTRAINT chk_sla_window CHECK (window_end > window_start),
    CONSTRAINT chk_sla_scope_id
        CHECK (
            (scope_type = 'TENANT' AND scope_id IS NULL)
            OR (scope_type IN ('SITE', 'EVSE') AND length(trim(scope_id)) > 0)
        )
);

CREATE TABLE sla_metric_snapshots (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL,
    window_id VARCHAR(64) NOT NULL REFERENCES sla_observation_windows(id),
    metric_type VARCHAR(64) NOT NULL,
    numerator BIGINT NOT NULL DEFAULT 0,
    denominator BIGINT NOT NULL DEFAULT 0,
    ratio_bps INT,
    sample_size INT NOT NULL DEFAULT 0,
    insufficient_data BOOLEAN NOT NULL DEFAULT TRUE,
    provenance TEXT NOT NULL,
    computed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_sla_metric_type CHECK (metric_type IN (
        'SUCCESSFUL_START_RATIO',
        'AVAILABILITY',
        'STALE_RATE',
        'MTTR_SECONDS'
    )),
    CONSTRAINT chk_sla_numerator CHECK (numerator >= 0),
    CONSTRAINT chk_sla_denominator CHECK (denominator >= 0),
    CONSTRAINT chk_sla_sample CHECK (sample_size >= 0),
    CONSTRAINT chk_sla_ratio_bps
        CHECK (ratio_bps IS NULL OR (ratio_bps >= 0 AND ratio_bps <= 10000)),
    CONSTRAINT chk_sla_zero_denominator
        CHECK (
            (denominator = 0 AND ratio_bps IS NULL AND insufficient_data = TRUE)
            OR (denominator > 0)
        ),
    CONSTRAINT uq_sla_metric_window_type UNIQUE (window_id, metric_type)
);

CREATE INDEX idx_sla_windows_org ON sla_observation_windows (organization_id, window_start DESC);
CREATE INDEX idx_sla_metrics_org ON sla_metric_snapshots (organization_id, metric_type, computed_at DESC);

COMMENT ON TABLE sla_metric_snapshots IS
    'OPS-04 metric snapshots; zero denominator never yields 100% ratio.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_operations_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE sla_observation_windows TO voltgrid_operations_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE sla_observation_windows FROM voltgrid_operations_runtime;
        GRANT SELECT, INSERT, UPDATE ON TABLE sla_metric_snapshots TO voltgrid_operations_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE sla_metric_snapshots FROM voltgrid_operations_runtime;
    END IF;
END
$$;
