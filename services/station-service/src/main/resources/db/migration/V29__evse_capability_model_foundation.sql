-- CORE-03: separate EVSE identity and optional connector capability metadata.
-- Unknown ratings/capabilities remain NULL — do not invent hardware evidence.

CREATE TABLE station_evses (
    station_id VARCHAR(255) NOT NULL REFERENCES charging_stations(id) ON DELETE CASCADE,
    evse_id INTEGER NOT NULL,
    manufacturer VARCHAR(128),
    model VARCHAR(128),
    firmware_version VARCHAR(128),
    capability_source VARCHAR(64),
    capability_verified_at TIMESTAMPTZ,
    metadata_version INTEGER NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (station_id, evse_id),
    CONSTRAINT chk_station_evses_evse_id CHECK (evse_id > 0),
    CONSTRAINT chk_station_evses_metadata_version CHECK (metadata_version >= 1)
);

INSERT INTO station_evses (station_id, evse_id)
SELECT DISTINCT station_id, evse_id
FROM station_connectors
ON CONFLICT DO NOTHING;

ALTER TABLE station_connectors
    ADD COLUMN connector_standard VARCHAR(64),
    ADD COLUMN power_type VARCHAR(8),
    ADD COLUMN rated_current_amps NUMERIC(8, 2),
    ADD COLUMN rated_power_kw NUMERIC(8, 2),
    ADD COLUMN supported_commands_json TEXT,
    ADD COLUMN capability_source VARCHAR(64),
    ADD COLUMN capability_verified_at TIMESTAMPTZ,
    ADD COLUMN capability_version INTEGER NOT NULL DEFAULT 1;

ALTER TABLE station_connectors
    ADD CONSTRAINT chk_station_connectors_power_type
        CHECK (power_type IS NULL OR power_type IN ('AC', 'DC')),
    ADD CONSTRAINT chk_station_connectors_rated_current
        CHECK (rated_current_amps IS NULL OR rated_current_amps > 0),
    ADD CONSTRAINT chk_station_connectors_rated_power
        CHECK (rated_power_kw IS NULL OR rated_power_kw > 0),
    ADD CONSTRAINT chk_station_connectors_capability_version
        CHECK (capability_version >= 1),
    ADD CONSTRAINT fk_station_connectors_evse
        FOREIGN KEY (station_id, evse_id)
        REFERENCES station_evses (station_id, evse_id);

COMMENT ON TABLE station_evses IS 'EVSE identity separate from connectors (CORE-03).';
COMMENT ON COLUMN station_connectors.connector_standard IS 'Connector standard; NULL means unknown.';
COMMENT ON COLUMN station_connectors.power_type IS 'AC or DC; NULL means unknown.';
COMMENT ON COLUMN station_connectors.rated_current_amps IS 'Rated current; NULL means unknown.';
COMMENT ON COLUMN station_connectors.rated_power_kw IS 'Rated power kW; NULL means unknown.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE station_evses TO voltgrid_station_runtime;
        REVOKE TRUNCATE ON TABLE station_evses FROM voltgrid_station_runtime;
    END IF;
END
$$;
