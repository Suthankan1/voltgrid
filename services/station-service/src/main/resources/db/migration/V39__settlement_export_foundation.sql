-- ADM-05: immutable settlement period snapshots and bounded export jobs.
-- Totals must trace to ledger/receipt sources; never invent revenue.
-- Roaming partner export stays DISABLED until INT-02 is authorized.

CREATE TABLE settlement_period_snapshots (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    scope_type VARCHAR(32) NOT NULL,
    scope_id VARCHAR(64),
    period_start TIMESTAMPTZ NOT NULL,
    period_end TIMESTAMPTZ NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'LKR',
    gross_minor BIGINT NOT NULL,
    refund_minor BIGINT NOT NULL,
    fee_minor BIGINT NOT NULL,
    net_minor BIGINT NOT NULL,
    source_entry_count INT NOT NULL,
    missing_source_count INT NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    closed_at TIMESTAMPTZ,
    CONSTRAINT chk_settlement_scope_type CHECK (scope_type IN ('CPO', 'HOST', 'ROAMING_PARTNER')),
    CONSTRAINT chk_settlement_period CHECK (period_end > period_start),
    CONSTRAINT chk_settlement_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT chk_settlement_amounts CHECK (
        gross_minor >= 0 AND refund_minor >= 0 AND fee_minor >= 0
        AND net_minor = gross_minor - refund_minor - fee_minor
    ),
    CONSTRAINT chk_settlement_counts CHECK (source_entry_count >= 0 AND missing_source_count >= 0),
    CONSTRAINT chk_settlement_status CHECK (status IN ('OPEN', 'CLOSED')),
    CONSTRAINT chk_settlement_close_consistency
        CHECK (
            (status = 'OPEN' AND closed_at IS NULL)
            OR (status = 'CLOSED' AND closed_at IS NOT NULL)
        ),
    CONSTRAINT uq_settlement_period_scope
        UNIQUE (organization_id, scope_type, scope_id, period_start, period_end)
);

CREATE TABLE settlement_export_jobs (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    snapshot_id VARCHAR(64) NOT NULL REFERENCES settlement_period_snapshots(id),
    format VARCHAR(16) NOT NULL DEFAULT 'CSV',
    status VARCHAR(32) NOT NULL DEFAULT 'READY',
    row_count INT NOT NULL DEFAULT 0,
    content_sha256 VARCHAR(64),
    created_by VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_settlement_export_format CHECK (format IN ('CSV')),
    CONSTRAINT chk_settlement_export_status CHECK (status IN ('READY', 'FAILED', 'EXPIRED')),
    CONSTRAINT chk_settlement_export_rows CHECK (row_count >= 0),
    CONSTRAINT chk_settlement_export_by CHECK (length(trim(created_by)) > 0)
);

CREATE INDEX idx_settlement_snapshots_org_period
    ON settlement_period_snapshots (organization_id, period_start DESC);
CREATE INDEX idx_settlement_exports_snapshot
    ON settlement_export_jobs (snapshot_id, created_at DESC);

COMMENT ON TABLE settlement_period_snapshots IS
    'ADM-05 immutable period snapshots; missing sources flagged, revenue never invented.';
COMMENT ON TABLE settlement_export_jobs IS
    'ADM-05 bounded CSV export jobs with formula-injection-safe content.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE settlement_period_snapshots TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE settlement_period_snapshots FROM voltgrid_station_runtime;
        GRANT SELECT, INSERT, UPDATE ON TABLE settlement_export_jobs TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE settlement_export_jobs FROM voltgrid_station_runtime;
    END IF;
END
$$;
