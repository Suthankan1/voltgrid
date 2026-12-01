-- OPS-02: operational ticket / incident intake foundation.
-- Incident state is separate from equipment status; do not infer fault from offline alone.
-- Partner APIs, OCPI, payments, and CommercialActivationGate remain disabled/unwired.

CREATE TABLE operational_tickets (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL,
    reference_code VARCHAR(64) NOT NULL,
    source VARCHAR(64) NOT NULL,
    severity VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    station_id VARCHAR(255),
    transaction_id VARCHAR(255),
    connector_key VARCHAR(64),
    subject VARCHAR(255) NOT NULL,
    details TEXT,
    owner_subject_id VARCHAR(255) NOT NULL,
    assignee_subject_id VARCHAR(255),
    idempotency_key VARCHAR(128) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    resolved_at TIMESTAMPTZ,
    closed_at TIMESTAMPTZ,
    CONSTRAINT chk_operational_tickets_source
        CHECK (source IN ('CUSTOMER_COMPLAINT', 'OPERATOR_REPORT', 'OBSERVABILITY_ALERT')),
    CONSTRAINT chk_operational_tickets_severity
        CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_operational_tickets_status
        CHECK (status IN ('OPEN', 'ASSIGNED', 'RESOLVED', 'CLOSED')),
    CONSTRAINT chk_operational_tickets_subject
        CHECK (length(trim(subject)) > 0),
    CONSTRAINT chk_operational_tickets_owner
        CHECK (length(trim(owner_subject_id)) > 0),
    CONSTRAINT uq_operational_tickets_org_reference
        UNIQUE (organization_id, reference_code),
    CONSTRAINT uq_operational_tickets_org_idempotency
        UNIQUE (organization_id, idempotency_key)
);

CREATE INDEX idx_operational_tickets_org_status_updated
    ON operational_tickets (organization_id, status, updated_at DESC);

CREATE INDEX idx_operational_tickets_org_station
    ON operational_tickets (organization_id, station_id);

CREATE TABLE operational_ticket_transitions (
    id VARCHAR(64) PRIMARY KEY,
    ticket_id VARCHAR(64) NOT NULL REFERENCES operational_tickets(id),
    organization_id VARCHAR(64) NOT NULL,
    from_status VARCHAR(32),
    to_status VARCHAR(32) NOT NULL,
    actor_subject_id VARCHAR(255) NOT NULL,
    note TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_operational_ticket_transitions_to
        CHECK (to_status IN ('OPEN', 'ASSIGNED', 'RESOLVED', 'CLOSED'))
);

CREATE INDEX idx_operational_ticket_transitions_ticket
    ON operational_ticket_transitions (ticket_id, created_at);

COMMENT ON TABLE operational_tickets IS
    'OPS-02 tickets; state is not equipment status and must not be inferred from offline alone.';
