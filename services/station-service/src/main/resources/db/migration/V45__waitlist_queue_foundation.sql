-- DRV-09: opt-in waitlist distinct from reservations.
-- ETA is uncertain; start time is never guaranteed.

CREATE TABLE waitlist_entries (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    driver_subject_id VARCHAR(255) NOT NULL,
    station_id VARCHAR(255) NOT NULL,
    evse_id INT NOT NULL,
    position INT NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'WAITING',
    expires_at TIMESTAMPTZ NOT NULL,
    eta_seconds INT,
    eta_sample_size INT NOT NULL DEFAULT 0,
    eta_uncertain BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_waitlist_driver CHECK (length(trim(driver_subject_id)) > 0),
    CONSTRAINT chk_waitlist_evse CHECK (evse_id > 0),
    CONSTRAINT chk_waitlist_position CHECK (position >= 1),
    CONSTRAINT chk_waitlist_eta_sample CHECK (eta_sample_size >= 0),
    CONSTRAINT chk_waitlist_eta_seconds CHECK (eta_seconds IS NULL OR eta_seconds >= 0),
    CONSTRAINT chk_waitlist_status CHECK (status IN (
        'WAITING',
        'NOTIFIED',
        'CANCELED',
        'EXPIRED',
        'NO_SHOW',
        'FULFILLED'
    )),
    CONSTRAINT uq_waitlist_active_driver UNIQUE (organization_id, station_id, evse_id, driver_subject_id)
);

CREATE INDEX idx_waitlist_queue ON waitlist_entries (station_id, evse_id, status, position);
CREATE INDEX idx_waitlist_driver ON waitlist_entries (organization_id, driver_subject_id, created_at DESC);

COMMENT ON TABLE waitlist_entries IS
    'DRV-09 waitlist distinct from reservations; ETA uncertain; no guaranteed start.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE waitlist_entries TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE waitlist_entries FROM voltgrid_station_runtime;
    END IF;
END
$$;
