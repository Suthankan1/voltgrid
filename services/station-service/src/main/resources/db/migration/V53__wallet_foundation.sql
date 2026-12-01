-- PAY-04: wallet/credits sandbox ledger.
-- Live top-up/capture/payout stays DISABLED.

CREATE TABLE wallet_accounts (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    owner_subject_id VARCHAR(128) NOT NULL,
    available_balance_lkr NUMERIC(14,2) NOT NULL DEFAULT 0,
    held_balance_lkr NUMERIC(14,2) NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL,
    live_money_movement_authorized BOOLEAN NOT NULL DEFAULT FALSE,
    note TEXT NOT NULL,
    version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_wallet_owner UNIQUE (organization_id, owner_subject_id),
    CONSTRAINT chk_wallet_available CHECK (available_balance_lkr >= 0),
    CONSTRAINT chk_wallet_held CHECK (held_balance_lkr >= 0),
    CONSTRAINT chk_wallet_live_gate CHECK (live_money_movement_authorized = FALSE),
    CONSTRAINT chk_wallet_version CHECK (version >= 1),
    CONSTRAINT chk_wallet_status CHECK (status IN ('ACTIVE_SANDBOX', 'FROZEN', 'CLOSED')),
    CONSTRAINT chk_wallet_note CHECK (length(trim(note)) > 0)
);

CREATE INDEX idx_wallet_org ON wallet_accounts (organization_id, status);

COMMENT ON TABLE wallet_accounts IS
    'PAY-04 sandbox wallets; live_money_movement_authorized always false.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE wallet_accounts TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE wallet_accounts FROM voltgrid_station_runtime;
    END IF;
END
$$;
