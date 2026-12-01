-- DRV-08: reservation requests with overlap protection.
-- Local REQUESTED/PENDING is not a charger-confirmed guarantee.
-- Charger-confirmed / OCPI reservation stays DISABLED.

CREATE TABLE reservations (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    driver_subject_id VARCHAR(255) NOT NULL,
    station_id VARCHAR(255) NOT NULL,
    evse_id INT NOT NULL,
    status VARCHAR(32) NOT NULL,
    window_start TIMESTAMPTZ NOT NULL,
    window_end TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    fee_disclosure TEXT NOT NULL,
    cancellation_reason VARCHAR(512),
    capability_ok BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_reservation_driver CHECK (length(trim(driver_subject_id)) > 0),
    CONSTRAINT chk_reservation_evse CHECK (evse_id > 0),
    CONSTRAINT chk_reservation_window CHECK (window_end > window_start),
    CONSTRAINT chk_reservation_status CHECK (status IN (
        'REQUESTED',
        'PENDING',
        'CONFIRMED',
        'REJECTED',
        'EXPIRED',
        'CANCELED',
        'NO_SHOW',
        'UNCERTAIN'
    )),
    CONSTRAINT chk_reservation_idempotency CHECK (length(trim(idempotency_key)) > 0),
    CONSTRAINT uq_reservation_idempotency UNIQUE (organization_id, idempotency_key)
);

-- Prevent overlapping active reservations on the same EVSE.
CREATE UNIQUE INDEX uq_reservation_active_overlap
    ON reservations (
        organization_id,
        station_id,
        evse_id,
        window_start,
        window_end
    )
    WHERE status IN ('REQUESTED', 'PENDING', 'CONFIRMED');

CREATE INDEX idx_reservations_driver
    ON reservations (organization_id, driver_subject_id, created_at DESC);
CREATE INDEX idx_reservations_evse_window
    ON reservations (station_id, evse_id, window_start, window_end);

COMMENT ON TABLE reservations IS
    'DRV-08 reservation requests; CONFIRMED requires charger confirmation (currently gated DISABLED).';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE reservations TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE reservations FROM voltgrid_station_runtime;
    END IF;
END
$$;
