-- PAY-05: immutable session receipts foundation (LKR).
-- Payment capture / licensed gateway remain disabled; payment_status defaults to UNSETTLED.
-- Do not label UNSETTLED rows as paid invoices. Tax field semantics remain counsel-gated.

CREATE TABLE session_receipt_sequences (
    organization_id VARCHAR(64) PRIMARY KEY REFERENCES organizations(id),
    next_sequence BIGINT NOT NULL DEFAULT 1,
    CONSTRAINT chk_session_receipt_sequences_next CHECK (next_sequence >= 1)
);

CREATE TABLE session_receipts (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    receipt_number VARCHAR(64) NOT NULL,
    receipt_sequence BIGINT NOT NULL,
    station_id VARCHAR(255) NOT NULL REFERENCES charging_stations(id),
    transaction_id VARCHAR(255) NOT NULL,
    site_id VARCHAR(64),
    evse_id INTEGER,
    quote_id VARCHAR(64) REFERENCES tariff_quote_snapshots(id),
    tariff_version_id VARCHAR(64) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'LKR',
    timezone VARCHAR(64) NOT NULL,
    rounding_policy VARCHAR(64) NOT NULL,
    lifecycle_status VARCHAR(32) NOT NULL,
    payment_status VARCHAR(32) NOT NULL,
    payment_intent_id VARCHAR(64),
    components_json TEXT NOT NULL,
    usage_json TEXT NOT NULL,
    bill_json TEXT NOT NULL,
    total_lkr NUMERIC(18, 2) NOT NULL,
    adjusts_receipt_id VARCHAR(64) REFERENCES session_receipts(id),
    issued_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(255) NOT NULL,
    CONSTRAINT chk_session_receipts_currency CHECK (currency = 'LKR'),
    CONSTRAINT chk_session_receipts_rounding CHECK (rounding_policy IN ('HALF_UP_SCALE_2')),
    CONSTRAINT chk_session_receipts_lifecycle
        CHECK (lifecycle_status IN ('PENDING', 'ISSUED')),
    CONSTRAINT chk_session_receipts_payment
        CHECK (payment_status IN ('UNSETTLED', 'FAILED_CAPTURE', 'SETTLED')),
    CONSTRAINT chk_session_receipts_sequence CHECK (receipt_sequence >= 1),
    CONSTRAINT chk_session_receipts_issued_at
        CHECK (
            (lifecycle_status = 'ISSUED' AND issued_at IS NOT NULL)
            OR (lifecycle_status = 'PENDING' AND issued_at IS NULL)
        ),
    CONSTRAINT chk_session_receipts_settled_payment
        CHECK (
            payment_status <> 'SETTLED'
            OR (payment_intent_id IS NOT NULL AND length(trim(payment_intent_id)) > 0)
        ),
    CONSTRAINT uq_session_receipts_number UNIQUE (organization_id, receipt_number)
);

CREATE UNIQUE INDEX uq_session_receipts_final_per_session
    ON session_receipts (organization_id, station_id, transaction_id)
    WHERE lifecycle_status = 'ISSUED' AND adjusts_receipt_id IS NULL;

CREATE INDEX idx_session_receipts_org_created
    ON session_receipts (organization_id, created_at DESC);

CREATE INDEX idx_session_receipts_station_tx
    ON session_receipts (station_id, transaction_id);

COMMENT ON TABLE session_receipts IS 'PAY-05 immutable session receipts; UNSETTLED is not a paid invoice.';
COMMENT ON COLUMN session_receipts.payment_intent_id IS 'Null until licensed gateway (PAY-02) issues an intent.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE session_receipt_sequences TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE session_receipt_sequences FROM voltgrid_station_runtime;

        -- Receipts are append/read only at the privilege layer.
        GRANT SELECT, INSERT ON TABLE session_receipts TO voltgrid_station_runtime;
        REVOKE UPDATE, DELETE, TRUNCATE ON TABLE session_receipts FROM voltgrid_station_runtime;
    END IF;
END
$$;
