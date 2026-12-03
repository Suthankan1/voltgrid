CREATE INDEX idx_station_status_org_status_station
    ON station_status_projections (organization_id, current_status, station_id);
