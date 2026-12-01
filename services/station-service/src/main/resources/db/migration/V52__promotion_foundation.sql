-- PAY-07: promotions / idle / off-peak rule foundation.
-- Live application to charging sessions stays DISABLED.

CREATE TABLE promotion_rules (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    site_id VARCHAR(64) REFERENCES sites(id),
    kind VARCHAR(32) NOT NULL,
    disclosure_text TEXT NOT NULL,
    percent_off NUMERIC(5,2),
    effective_from TIMESTAMPTZ NOT NULL,
    effective_to TIMESTAMPTZ,
    status VARCHAR(32) NOT NULL,
    live_application_authorized BOOLEAN NOT NULL DEFAULT FALSE,
    note TEXT NOT NULL,
    version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_promo_kind CHECK (kind IN ('OFF_PEAK', 'IDLE_FEE_WAIVER', 'PERCENT_DISCOUNT')),
    CONSTRAINT chk_promo_percent CHECK (
        percent_off IS NULL OR (percent_off > 0 AND percent_off <= 100)
    ),
    CONSTRAINT chk_promo_window CHECK (effective_to IS NULL OR effective_to > effective_from),
    CONSTRAINT chk_promo_live_gate CHECK (live_application_authorized = FALSE),
    CONSTRAINT chk_promo_version CHECK (version >= 1),
    CONSTRAINT chk_promo_status CHECK (status IN (
        'DRAFT', 'PUBLISHED_SANDBOX', 'SUPERSEDED', 'CANCELED'
    )),
    CONSTRAINT chk_promo_disclosure CHECK (length(trim(disclosure_text)) > 0),
    CONSTRAINT chk_promo_note CHECK (length(trim(note)) > 0)
);

CREATE INDEX idx_promo_org_status ON promotion_rules (organization_id, status, effective_from DESC);

COMMENT ON TABLE promotion_rules IS
    'PAY-07 sandbox promotion rules; live_application_authorized always false.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE promotion_rules TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE promotion_rules FROM voltgrid_station_runtime;
    END IF;
END
$$;
