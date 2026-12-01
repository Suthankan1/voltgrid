-- PAY-02: Licensed gateway sandbox payment intents.
-- Live provider capture stays DISABLED. No PAN/CVV columns.

CREATE TABLE licensed_gateway_payment_intents (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    idempotency_key VARCHAR(128) NOT NULL,
    session_or_order_id VARCHAR(128) NOT NULL,
    payment_option VARCHAR(64) NOT NULL,
    amount_lkr NUMERIC(14,2) NOT NULL,
    currency_code VARCHAR(3) NOT NULL DEFAULT 'LKR',
    expires_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(32) NOT NULL,
    provider_reference VARCHAR(128),
    callback_nonce VARCHAR(128),
    live_capture_authorized BOOLEAN NOT NULL DEFAULT FALSE,
    disclosure_note TEXT NOT NULL,
    version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_lgw_idempotency UNIQUE (organization_id, idempotency_key),
    CONSTRAINT chk_lgw_amount CHECK (amount_lkr > 0),
    CONSTRAINT chk_lgw_currency CHECK (currency_code = 'LKR'),
    CONSTRAINT chk_lgw_live_gate CHECK (live_capture_authorized = FALSE),
    CONSTRAINT chk_lgw_version CHECK (version >= 1),
    CONSTRAINT chk_lgw_option CHECK (payment_option IN (
        'HOSTED_CARD_CHECKOUT', 'BANK_ACCOUNT_REDIRECT'
    )),
    CONSTRAINT chk_lgw_status CHECK (status IN (
        'CREATED_SANDBOX', 'PENDING_SANDBOX', 'SUCCEEDED_SANDBOX',
        'DECLINED_SANDBOX', 'CANCELED_SANDBOX', 'EXPIRED', 'UNCERTAIN_SANDBOX'
    )),
    CONSTRAINT chk_lgw_note CHECK (length(trim(disclosure_note)) > 0)
);

CREATE INDEX idx_lgw_org_status ON licensed_gateway_payment_intents (organization_id, status, expires_at);

COMMENT ON TABLE licensed_gateway_payment_intents IS
    'PAY-02 sandbox licensed-gateway intents; two options; live_capture_authorized always false; no PAN/CVV.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE licensed_gateway_payment_intents TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE licensed_gateway_payment_intents FROM voltgrid_station_runtime;
    END IF;
END
$$;
