-- PAY-06: refunds / disputes / reconciliation foundation (LKR, no real funds).
-- Licensed gateway capture/payout stays disabled. Ledger is append-only.

CREATE TABLE financial_ledger_entries (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    entry_group_id VARCHAR(64) NOT NULL,
    entry_type VARCHAR(16) NOT NULL,
    amount_lkr NUMERIC(18, 2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'LKR',
    account_code VARCHAR(64) NOT NULL,
    reference_type VARCHAR(32) NOT NULL,
    reference_id VARCHAR(64) NOT NULL,
    station_id VARCHAR(255),
    transaction_id VARCHAR(255),
    receipt_id VARCHAR(64) REFERENCES session_receipts(id),
    idempotency_key VARCHAR(128) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(255) NOT NULL,
    CONSTRAINT chk_ledger_entry_type CHECK (entry_type IN ('DEBIT', 'CREDIT')),
    CONSTRAINT chk_ledger_currency CHECK (currency = 'LKR'),
    CONSTRAINT chk_ledger_amount_positive CHECK (amount_lkr > 0),
    CONSTRAINT uq_ledger_idempotency UNIQUE (organization_id, idempotency_key)
);

CREATE INDEX idx_ledger_org_created ON financial_ledger_entries (organization_id, created_at DESC);
CREATE INDEX idx_ledger_group ON financial_ledger_entries (entry_group_id);
CREATE INDEX idx_ledger_reference ON financial_ledger_entries (reference_type, reference_id);

CREATE TABLE refund_requests (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    receipt_id VARCHAR(64) NOT NULL REFERENCES session_receipts(id),
    station_id VARCHAR(255) NOT NULL,
    transaction_id VARCHAR(255) NOT NULL,
    amount_lkr NUMERIC(18, 2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'LKR',
    status VARCHAR(32) NOT NULL,
    reason_code VARCHAR(64) NOT NULL,
    provider_payout_status VARCHAR(32) NOT NULL DEFAULT 'DISABLED',
    ledger_group_id VARCHAR(64),
    idempotency_key VARCHAR(128) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(255) NOT NULL,
    CONSTRAINT chk_refund_currency CHECK (currency = 'LKR'),
    CONSTRAINT chk_refund_amount_positive CHECK (amount_lkr > 0),
    CONSTRAINT chk_refund_status
        CHECK (status IN ('REQUESTED', 'APPROVED_LOCAL', 'REJECTED', 'NEEDS_REVIEW')),
    CONSTRAINT chk_refund_provider_payout
        CHECK (provider_payout_status IN ('DISABLED', 'PENDING', 'SENT', 'FAILED')),
    CONSTRAINT uq_refund_idempotency UNIQUE (organization_id, idempotency_key)
);

CREATE INDEX idx_refund_requests_org_created ON refund_requests (organization_id, created_at DESC);
CREATE INDEX idx_refund_requests_receipt ON refund_requests (receipt_id);

CREATE TABLE reconciliation_discrepancies (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    discrepancy_type VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'LKR',
    expected_amount_lkr NUMERIC(18, 2),
    observed_amount_lkr NUMERIC(18, 2),
    station_id VARCHAR(255),
    transaction_id VARCHAR(255),
    receipt_id VARCHAR(64) REFERENCES session_receipts(id),
    provider_event_id VARCHAR(128),
    details TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at TIMESTAMPTZ,
    CONSTRAINT chk_recon_currency CHECK (currency = 'LKR'),
    CONSTRAINT chk_recon_status
        CHECK (status IN ('OPEN', 'RESOLVED', 'IGNORED')),
    CONSTRAINT chk_recon_type CHECK (discrepancy_type IN (
        'AMOUNT_MISMATCH',
        'CURRENCY_MISMATCH',
        'MISSING_RECEIPT',
        'DUPLICATE_PROVIDER_EVENT',
        'INCOMPLETE_SESSION',
        'PROVIDER_OUTAGE'
    ))
);

CREATE INDEX idx_recon_org_status ON reconciliation_discrepancies (organization_id, status, created_at DESC);

CREATE TABLE provider_webhook_inbox (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    provider_code VARCHAR(64) NOT NULL,
    provider_event_id VARCHAR(128) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    payload_hash VARCHAR(128) NOT NULL,
    signature_valid BOOLEAN NOT NULL,
    processing_status VARCHAR(32) NOT NULL,
    amount_lkr NUMERIC(18, 2),
    currency CHAR(3),
    received_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    processed_at TIMESTAMPTZ,
    CONSTRAINT chk_webhook_status
        CHECK (processing_status IN ('RECEIVED', 'REJECTED', 'PROCESSED', 'NEEDS_RECONCILE')),
    CONSTRAINT uq_provider_webhook_event UNIQUE (provider_code, provider_event_id)
);

CREATE INDEX idx_provider_webhook_org ON provider_webhook_inbox (organization_id, received_at DESC);

COMMENT ON TABLE financial_ledger_entries IS 'PAY-06 append-only LKR ledger; no history rewrite.';
COMMENT ON TABLE refund_requests IS 'PAY-06 local refund requests; provider payout disabled by default.';
COMMENT ON TABLE reconciliation_discrepancies IS 'PAY-06 discrepancy queue; no fabricated balances.';
COMMENT ON TABLE provider_webhook_inbox IS 'PAY-06 idempotent webhook inbox; licensed gateway unwired.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT ON TABLE financial_ledger_entries TO voltgrid_station_runtime;
        REVOKE UPDATE, DELETE, TRUNCATE ON TABLE financial_ledger_entries FROM voltgrid_station_runtime;

        GRANT SELECT, INSERT, UPDATE ON TABLE refund_requests TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE refund_requests FROM voltgrid_station_runtime;

        GRANT SELECT, INSERT, UPDATE ON TABLE reconciliation_discrepancies TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE reconciliation_discrepancies FROM voltgrid_station_runtime;

        GRANT SELECT, INSERT, UPDATE ON TABLE provider_webhook_inbox TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE provider_webhook_inbox FROM voltgrid_station_runtime;
    END IF;
END
$$;
