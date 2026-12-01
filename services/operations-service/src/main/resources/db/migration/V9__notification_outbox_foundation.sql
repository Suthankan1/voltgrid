-- OPS-03: notification outbox / preferences foundation.
-- Paid email/SMS/push providers remain disabled; local capture only until approval.

CREATE TABLE notification_preferences (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL,
    recipient_subject_id VARCHAR(255) NOT NULL,
    channel VARCHAR(32) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    opted_in BOOLEAN NOT NULL DEFAULT FALSE,
    locale VARCHAR(16) NOT NULL DEFAULT 'en',
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_notification_preferences_channel
        CHECK (channel IN ('EMAIL', 'SMS', 'PUSH', 'IN_APP')),
    CONSTRAINT uq_notification_preferences_scope
        UNIQUE (organization_id, recipient_subject_id, channel, event_type)
);

CREATE TABLE notification_outbox (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL,
    recipient_subject_id VARCHAR(255) NOT NULL,
    channel VARCHAR(32) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    idempotency_key VARCHAR(160) NOT NULL,
    locale VARCHAR(16) NOT NULL,
    template_key VARCHAR(128) NOT NULL,
    payload_redacted TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    last_error TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_notification_outbox_channel
        CHECK (channel IN ('EMAIL', 'SMS', 'PUSH', 'IN_APP')),
    CONSTRAINT chk_notification_outbox_status
        CHECK (status IN ('QUEUED', 'SENT_LOCAL', 'FAILED', 'SKIPPED_OPT_OUT', 'QUARANTINED')),
    CONSTRAINT uq_notification_outbox_idempotency
        UNIQUE (organization_id, idempotency_key)
);

CREATE INDEX idx_notification_outbox_org_status
    ON notification_outbox (organization_id, status, created_at DESC);

COMMENT ON TABLE notification_outbox IS
    'OPS-03 notification outbox; QUEUED/SENT_LOCAL is not provider delivery proof. Paid providers disabled.';
