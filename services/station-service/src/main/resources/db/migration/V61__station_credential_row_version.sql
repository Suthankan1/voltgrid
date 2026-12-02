-- VG-205 selective optimistic lock for station_credentials.
-- StationCredentialService mutates ACTIVE/ROTATED rows in place on rotate/revoke,
-- so JPA @Version is safe (unlike charging_stations rebuild writers).
ALTER TABLE station_credentials
    ADD COLUMN IF NOT EXISTS row_version BIGINT NOT NULL DEFAULT 0;
