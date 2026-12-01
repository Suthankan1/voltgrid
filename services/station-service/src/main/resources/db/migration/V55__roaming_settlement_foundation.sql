-- INT-02: roaming CDR reconcile drafts.
-- Live partner settlement / export stays DISABLED.

CREATE TABLE roaming_cdr_reconcile_records (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    partner_party_id VARCHAR(64) NOT NULL,
    cdr_id VARCHAR(128) NOT NULL,
    tariff_version_id VARCHAR(64) NOT NULL,
    expected_amount_lkr NUMERIC(14,2) NOT NULL,
    partner_amount_lkr NUMERIC(14,2) NOT NULL,
    status VARCHAR(32) NOT NULL,
    live_settlement_authorized BOOLEAN NOT NULL DEFAULT FALSE,
    note TEXT NOT NULL,
    version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_rcr_expected CHECK (expected_amount_lkr >= 0),
    CONSTRAINT chk_rcr_partner CHECK (partner_amount_lkr >= 0),
    CONSTRAINT chk_rcr_live_gate CHECK (live_settlement_authorized = FALSE),
    CONSTRAINT chk_rcr_version CHECK (version >= 1),
    CONSTRAINT chk_rcr_status CHECK (status IN (
        'DRAFT', 'MATCHED_SANDBOX', 'MISMATCH', 'SUPERSEDED'
    )),
    CONSTRAINT chk_rcr_note CHECK (length(trim(note)) > 0)
);

CREATE INDEX idx_rcr_org_status ON roaming_cdr_reconcile_records (organization_id, status, created_at DESC);

COMMENT ON TABLE roaming_cdr_reconcile_records IS
    'INT-02 sandbox roaming CDR reconcile; live_settlement_authorized always false.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE roaming_cdr_reconcile_records TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE roaming_cdr_reconcile_records FROM voltgrid_station_runtime;
    END IF;
END
$$;
