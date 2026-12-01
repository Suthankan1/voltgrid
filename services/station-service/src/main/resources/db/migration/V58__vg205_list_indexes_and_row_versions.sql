-- VG-205: tenant-scoped list covering indexes + selective optimistic locking.

CREATE INDEX IF NOT EXISTS idx_charging_stations_org_id
    ON charging_stations (organization_id, id);

CREATE INDEX IF NOT EXISTS idx_sites_organization_id
    ON sites (organization_id, id);

CREATE INDEX IF NOT EXISTS idx_org_memberships_org_id
    ON organization_memberships (organization_id, id);

CREATE INDEX IF NOT EXISTS idx_org_memberships_user_id
    ON organization_memberships (user_id, id);

CREATE INDEX IF NOT EXISTS idx_charging_transactions_started
    ON charging_transactions (started_at DESC, station_id, transaction_id);

ALTER TABLE charging_stations
    ADD COLUMN IF NOT EXISTS row_version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE organization_memberships
    ADD COLUMN IF NOT EXISTS row_version BIGINT NOT NULL DEFAULT 0;
