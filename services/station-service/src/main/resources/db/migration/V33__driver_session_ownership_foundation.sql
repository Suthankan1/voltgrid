-- DRV-06: immutable driver↔session ownership linkage at authorization time.
-- Ownership is not inferred from current vehicle/member assignment.
-- Licensed payments, map tiles, and live hardware dispatch stay disabled.

CREATE TABLE driver_session_ownership (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    driver_subject_id VARCHAR(255) NOT NULL,
    station_id VARCHAR(255) NOT NULL,
    transaction_id VARCHAR(255) NOT NULL,
    linked_at TIMESTAMPTZ NOT NULL,
    linkage_source VARCHAR(64) NOT NULL,
    authorization_token_fingerprint VARCHAR(128),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_driver_session_ownership_station
        FOREIGN KEY (station_id) REFERENCES charging_stations(id),
    CONSTRAINT fk_driver_session_ownership_tx
        FOREIGN KEY (station_id, transaction_id)
        REFERENCES charging_transactions (station_id, transaction_id),
    CONSTRAINT chk_driver_session_ownership_subject
        CHECK (length(trim(driver_subject_id)) > 0),
    CONSTRAINT chk_driver_session_ownership_linkage_source
        CHECK (linkage_source IN (
            'AUTHORIZATION_ACCEPT',
            'REMOTE_START_ACCEPT',
            'MANUAL_OPERATOR_LINK'
        )),
    CONSTRAINT uq_driver_session_ownership_session
        UNIQUE (organization_id, station_id, transaction_id)
);

CREATE INDEX idx_driver_session_ownership_driver_linked
    ON driver_session_ownership (driver_subject_id, organization_id, linked_at DESC);

CREATE INDEX idx_driver_session_ownership_station_tx
    ON driver_session_ownership (station_id, transaction_id);

COMMENT ON TABLE driver_session_ownership IS
    'DRV-06 immutable auth-time driver session ownership; not mutable vehicle/member assignment.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT ON TABLE driver_session_ownership TO voltgrid_station_runtime;
        REVOKE UPDATE, DELETE, TRUNCATE ON TABLE driver_session_ownership FROM voltgrid_station_runtime;
    END IF;
END
$$;
