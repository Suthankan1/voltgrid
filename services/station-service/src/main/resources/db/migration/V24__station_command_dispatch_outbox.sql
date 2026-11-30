-- Durable command dispatch outbox (V24). The sealed payload is ciphertext, never the raw RFID token.
-- Unpublished rows are recovered after a crash. Delivery is at-least-once, keyed by the original OCPP message id.

ALTER TABLE station_commands ADD COLUMN IF NOT EXISTS organization_id VARCHAR(64);
ALTER TABLE station_commands ADD COLUMN IF NOT EXISTS token_fingerprint VARCHAR(64);

CREATE TABLE station_command_dispatches (
    command_id UUID PRIMARY KEY REFERENCES station_commands(id) ON DELETE CASCADE,
    station_id VARCHAR(255) NOT NULL,
    message_id VARCHAR(64) NOT NULL,
    action VARCHAR(64) NOT NULL,
    sealed_payload TEXT NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    claim_owner VARCHAR(64),
    claimed_at TIMESTAMPTZ,
    published_at TIMESTAMPTZ,
    last_error VARCHAR(128),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_station_command_dispatch_attempts CHECK (attempts >= 0 AND attempts <= 10)
);

CREATE INDEX idx_station_command_dispatches_unpublished
    ON station_command_dispatches (created_at)
    WHERE published_at IS NULL;

-- One open remote start identity per station. Completed commands release the identity.
CREATE UNIQUE INDEX uq_station_commands_open_remote_start
    ON station_commands (station_id, remote_start_id)
    WHERE remote_start_id IS NOT NULL
      AND status IN ('REQUESTED', 'PENDING', 'ACCEPTED');
