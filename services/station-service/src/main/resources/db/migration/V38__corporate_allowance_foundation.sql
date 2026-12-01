-- FLT-02: corporate allowance rules and reserve/consume/release ledger.
-- Settlement/provider payout stays DISABLED; monetary precision half-up scale 2.
-- Historical entries are append-oriented; no overspend from concurrent reserves.

CREATE TABLE fleet_allowance_rules (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    fleet_id VARCHAR(64) NOT NULL REFERENCES fleets(id),
    version INT NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'LKR',
    period_timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Colombo',
    period_start TIMESTAMPTZ NOT NULL,
    period_end TIMESTAMPTZ NOT NULL,
    budget_minor BIGINT NOT NULL,
    scope_type VARCHAR(32) NOT NULL,
    scope_id VARCHAR(255),
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_allowance_version CHECK (version >= 1),
    CONSTRAINT chk_allowance_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT chk_allowance_budget CHECK (budget_minor >= 0),
    CONSTRAINT chk_allowance_period CHECK (period_end > period_start),
    CONSTRAINT chk_allowance_scope_type CHECK (scope_type IN ('FLEET', 'DRIVER', 'VEHICLE')),
    CONSTRAINT chk_allowance_scope_id
        CHECK (
            (scope_type = 'FLEET' AND scope_id IS NULL)
            OR (scope_type IN ('DRIVER', 'VEHICLE') AND length(trim(scope_id)) > 0)
        ),
    CONSTRAINT chk_allowance_status CHECK (status IN ('ACTIVE', 'SUPERSEDED', 'DISABLED')),
    CONSTRAINT uq_allowance_rule_version UNIQUE (fleet_id, scope_type, scope_id, version)
);

CREATE TABLE fleet_allowance_ledger (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    fleet_id VARCHAR(64) NOT NULL REFERENCES fleets(id),
    rule_id VARCHAR(64) NOT NULL REFERENCES fleet_allowance_rules(id),
    operation VARCHAR(32) NOT NULL,
    amount_minor BIGINT NOT NULL,
    operation_ref VARCHAR(128) NOT NULL,
    session_ref VARCHAR(128),
    actor_id VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_allowance_ledger_operation
        CHECK (operation IN ('RESERVE', 'CONSUME', 'RELEASE', 'REFUND')),
    CONSTRAINT chk_allowance_ledger_amount CHECK (amount_minor > 0),
    CONSTRAINT chk_allowance_ledger_ref CHECK (length(trim(operation_ref)) > 0),
    CONSTRAINT uq_allowance_ledger_op_ref UNIQUE (organization_id, operation_ref)
);

CREATE INDEX idx_allowance_rules_fleet_period
    ON fleet_allowance_rules (fleet_id, period_start, period_end);
CREATE INDEX idx_allowance_ledger_rule
    ON fleet_allowance_ledger (rule_id, created_at);

COMMENT ON TABLE fleet_allowance_rules IS 'FLT-02 versioned corporate allowance rules.';
COMMENT ON TABLE fleet_allowance_ledger IS
    'FLT-02 append-oriented reserve/consume/release/refund; unique operation_ref.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE fleet_allowance_rules TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE fleet_allowance_rules FROM voltgrid_station_runtime;
        GRANT SELECT, INSERT ON TABLE fleet_allowance_ledger TO voltgrid_station_runtime;
        REVOKE UPDATE, DELETE, TRUNCATE ON TABLE fleet_allowance_ledger FROM voltgrid_station_runtime;
    END IF;
END
$$;
