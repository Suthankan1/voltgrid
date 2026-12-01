-- FLT-03: home/public/depot reimbursement claims.
-- Accounting export is separate from payout; automatic bank transfer stays DISABLED.

CREATE TABLE fleet_reimbursement_policies (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    fleet_id VARCHAR(64) NOT NULL REFERENCES fleets(id),
    version INT NOT NULL,
    charging_type VARCHAR(32) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'LKR',
    rate_minor_per_kwh BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    effective_from TIMESTAMPTZ NOT NULL,
    effective_to TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_reimb_policy_version CHECK (version >= 1),
    CONSTRAINT chk_reimb_policy_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT chk_reimb_policy_rate CHECK (rate_minor_per_kwh >= 0),
    CONSTRAINT chk_reimb_policy_charging_type CHECK (charging_type IN ('HOME', 'PUBLIC', 'DEPOT')),
    CONSTRAINT chk_reimb_policy_status CHECK (status IN ('ACTIVE', 'SUPERSEDED', 'DISABLED')),
    CONSTRAINT chk_reimb_policy_window
        CHECK (effective_to IS NULL OR effective_to > effective_from),
    CONSTRAINT uq_reimb_policy_version UNIQUE (fleet_id, charging_type, version)
);

CREATE TABLE fleet_reimbursement_claims (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    fleet_id VARCHAR(64) NOT NULL REFERENCES fleets(id),
    policy_id VARCHAR(64) NOT NULL REFERENCES fleet_reimbursement_policies(id),
    driver_subject_id VARCHAR(255) NOT NULL,
    vehicle_id VARCHAR(64),
    charging_type VARCHAR(32) NOT NULL,
    evidence_ref VARCHAR(128) NOT NULL,
    session_ref VARCHAR(128),
    energy_wh BIGINT NOT NULL,
    claimed_minor BIGINT NOT NULL,
    approved_minor BIGINT,
    currency CHAR(3) NOT NULL DEFAULT 'LKR',
    status VARCHAR(32) NOT NULL DEFAULT 'SUBMITTED',
    review_note VARCHAR(1024),
    policy_snapshot TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_reimb_claim_driver CHECK (length(trim(driver_subject_id)) > 0),
    CONSTRAINT chk_reimb_claim_evidence CHECK (length(trim(evidence_ref)) > 0),
    CONSTRAINT chk_reimb_claim_energy CHECK (energy_wh > 0),
    CONSTRAINT chk_reimb_claim_claimed CHECK (claimed_minor >= 0),
    CONSTRAINT chk_reimb_claim_approved CHECK (approved_minor IS NULL OR approved_minor >= 0),
    CONSTRAINT chk_reimb_claim_charging_type CHECK (charging_type IN ('HOME', 'PUBLIC', 'DEPOT')),
    CONSTRAINT chk_reimb_claim_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT chk_reimb_claim_status CHECK (status IN (
        'SUBMITTED',
        'REVIEWED',
        'APPROVED',
        'REJECTED',
        'ADJUSTED',
        'EXPORTED'
    )),
    CONSTRAINT uq_reimb_claim_evidence UNIQUE (organization_id, evidence_ref)
);

CREATE INDEX idx_reimb_policies_fleet ON fleet_reimbursement_policies (fleet_id, charging_type, status);
CREATE INDEX idx_reimb_claims_fleet_status ON fleet_reimbursement_claims (fleet_id, status, created_at DESC);
CREATE INDEX idx_reimb_claims_driver ON fleet_reimbursement_claims (organization_id, driver_subject_id);

COMMENT ON TABLE fleet_reimbursement_policies IS 'FLT-03 versioned reimbursement eligibility by charging type.';
COMMENT ON TABLE fleet_reimbursement_claims IS
    'FLT-03 reimbursement claims; unique evidence_ref; no automatic payout.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE fleet_reimbursement_policies TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE fleet_reimbursement_policies FROM voltgrid_station_runtime;
        GRANT SELECT, INSERT, UPDATE ON TABLE fleet_reimbursement_claims TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE fleet_reimbursement_claims FROM voltgrid_station_runtime;
    END IF;
END
$$;
