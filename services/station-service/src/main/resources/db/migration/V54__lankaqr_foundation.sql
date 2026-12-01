-- PAY-03: LANKAQR / ad-hoc QR sandbox payment intents.
-- Live acquirer capture stays DISABLED.

CREATE TABLE lankaqr_payment_intents (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    order_reference VARCHAR(128) NOT NULL,
    session_or_order_id VARCHAR(128) NOT NULL,
    amount_lkr NUMERIC(14,2) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(32) NOT NULL,
    live_capture_authorized BOOLEAN NOT NULL DEFAULT FALSE,
    disclosure_note TEXT NOT NULL,
    version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_lqr_order_ref UNIQUE (organization_id, order_reference),
    CONSTRAINT chk_lqr_amount CHECK (amount_lkr > 0),
    CONSTRAINT chk_lqr_live_gate CHECK (live_capture_authorized = FALSE),
    CONSTRAINT chk_lqr_version CHECK (version >= 1),
    CONSTRAINT chk_lqr_status CHECK (status IN (
        'CREATED_SANDBOX', 'EXPIRED', 'SUPERSEDED', 'CANCELED'
    )),
    CONSTRAINT chk_lqr_note CHECK (length(trim(disclosure_note)) > 0)
);

CREATE INDEX idx_lqr_org_status ON lankaqr_payment_intents (organization_id, status, expires_at);

COMMENT ON TABLE lankaqr_payment_intents IS
    'PAY-03 sandbox LANKAQR intents; live_capture_authorized always false.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE lankaqr_payment_intents TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE lankaqr_payment_intents FROM voltgrid_station_runtime;
    END IF;
END
$$;
