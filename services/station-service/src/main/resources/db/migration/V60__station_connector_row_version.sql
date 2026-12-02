-- VG-205 selective optimistic lock for station_connectors.
-- JpaStationConnectorWriter loads the managed row before applyStatus/applyCapability,
-- so JPA @Version is safe (unlike charging_stations rebuild writers).
ALTER TABLE station_connectors
    ADD COLUMN IF NOT EXISTS row_version BIGINT NOT NULL DEFAULT 0;
