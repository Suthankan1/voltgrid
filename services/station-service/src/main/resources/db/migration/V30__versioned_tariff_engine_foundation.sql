-- PAY-01: versioned tariff engine foundation (LKR decimal, immutable quotes).
-- No payment gateway wiring; CommercialActivationGate remains unwired.
-- Tax basis points in components_json are synthetic until counsel verifies rates.

CREATE TABLE tariff_versions (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    site_id VARCHAR(64) REFERENCES sites(id),
    station_id VARCHAR(255) REFERENCES charging_stations(id),
    evse_id INTEGER,
    scope VARCHAR(32) NOT NULL,
    version INTEGER NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'LKR',
    timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Colombo',
    rounding_policy VARCHAR(64) NOT NULL DEFAULT 'HALF_UP_SCALE_2',
    effective_from TIMESTAMPTZ NOT NULL,
    effective_to TIMESTAMPTZ,
    status VARCHAR(32) NOT NULL,
    components_json TEXT NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_tariff_versions_scope
        CHECK (scope IN ('ORGANIZATION', 'SITE', 'EVSE')),
    CONSTRAINT chk_tariff_versions_status
        CHECK (status IN ('DRAFT', 'ACTIVE', 'SUPERSEDED')),
    CONSTRAINT chk_tariff_versions_rounding
        CHECK (rounding_policy IN ('HALF_UP_SCALE_2')),
    CONSTRAINT chk_tariff_versions_currency
        CHECK (currency = 'LKR'),
    CONSTRAINT chk_tariff_versions_version
        CHECK (version >= 1),
    CONSTRAINT chk_tariff_versions_effective_window
        CHECK (effective_to IS NULL OR effective_to > effective_from),
    CONSTRAINT chk_tariff_versions_scope_keys
        CHECK (
            (scope = 'ORGANIZATION' AND site_id IS NULL AND station_id IS NULL AND evse_id IS NULL)
            OR (scope = 'SITE' AND site_id IS NOT NULL AND station_id IS NULL AND evse_id IS NULL)
            OR (
                scope = 'EVSE'
                AND site_id IS NOT NULL
                AND station_id IS NOT NULL
                AND evse_id IS NOT NULL
                AND evse_id > 0
            )
        )
);

CREATE UNIQUE INDEX uq_tariff_versions_scope_version
    ON tariff_versions (
        organization_id,
        scope,
        COALESCE(site_id, ''),
        COALESCE(station_id, ''),
        COALESCE(evse_id, 0),
        version
    );

CREATE INDEX idx_tariff_versions_org_status_effective
    ON tariff_versions (organization_id, status, effective_from);

CREATE INDEX idx_tariff_versions_site
    ON tariff_versions (site_id)
    WHERE site_id IS NOT NULL;

CREATE INDEX idx_tariff_versions_station_evse
    ON tariff_versions (station_id, evse_id)
    WHERE station_id IS NOT NULL;

CREATE TABLE tariff_quote_snapshots (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    site_id VARCHAR(64),
    station_id VARCHAR(255),
    evse_id INTEGER,
    tariff_version_id VARCHAR(64) NOT NULL REFERENCES tariff_versions(id),
    quoted_at TIMESTAMPTZ NOT NULL,
    timezone VARCHAR(64) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'LKR',
    rounding_policy VARCHAR(64) NOT NULL,
    components_json TEXT NOT NULL,
    usage_json TEXT NOT NULL,
    bill_json TEXT NOT NULL,
    total_lkr NUMERIC(18, 2) NOT NULL,
    outcome VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_tariff_quote_currency CHECK (currency = 'LKR'),
    CONSTRAINT chk_tariff_quote_rounding CHECK (rounding_policy IN ('HALF_UP_SCALE_2')),
    CONSTRAINT chk_tariff_quote_outcome CHECK (outcome IN ('CALCULATED', 'NEEDS_REVIEW'))
);

CREATE INDEX idx_tariff_quote_snapshots_org_quoted
    ON tariff_quote_snapshots (organization_id, quoted_at DESC);

COMMENT ON TABLE tariff_versions IS 'PAY-01 versioned tariffs; components immutable after insert.';
COMMENT ON TABLE tariff_quote_snapshots IS 'PAY-01 immutable pre-session quotes; append-only.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE tariff_versions TO voltgrid_station_runtime;
        REVOKE TRUNCATE ON TABLE tariff_versions FROM voltgrid_station_runtime;

        -- Quotes are append/read only at the privilege layer.
        GRANT SELECT, INSERT ON TABLE tariff_quote_snapshots TO voltgrid_station_runtime;
        REVOKE UPDATE, DELETE, TRUNCATE ON TABLE tariff_quote_snapshots FROM voltgrid_station_runtime;
    END IF;
END
$$;
