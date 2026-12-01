-- ENR-03: solar / BESS site telemetry and shadow optimization plans.
-- Live inverter/partner dispatch stays DISABLED; safe fallback on missing/stale telemetry.

CREATE TABLE site_solar_bess_snapshots (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    site_id VARCHAR(64) NOT NULL REFERENCES sites(id),
    observed_at TIMESTAMPTZ NOT NULL,
    meter_import_watts BIGINT,
    pv_generation_watts BIGINT,
    battery_power_watts BIGINT,
    battery_soc_percent INT,
    battery_min_soc_percent INT NOT NULL DEFAULT 10,
    battery_max_soc_percent INT NOT NULL DEFAULT 90,
    inverter_max_charge_watts INT,
    inverter_max_discharge_watts INT,
    grid_import_cap_watts INT,
    meter_freshness VARCHAR(16) NOT NULL,
    pv_freshness VARCHAR(16) NOT NULL,
    battery_freshness VARCHAR(16) NOT NULL,
    safe_fallback_active BOOLEAN NOT NULL DEFAULT TRUE,
    note TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_sbs_soc CHECK (battery_soc_percent IS NULL OR (battery_soc_percent BETWEEN 0 AND 100)),
    CONSTRAINT chk_sbs_min_soc CHECK (battery_min_soc_percent BETWEEN 0 AND 100),
    CONSTRAINT chk_sbs_max_soc CHECK (battery_max_soc_percent BETWEEN 0 AND 100),
    CONSTRAINT chk_sbs_soc_bounds CHECK (battery_min_soc_percent <= battery_max_soc_percent),
    CONSTRAINT chk_sbs_inverter_charge CHECK (inverter_max_charge_watts IS NULL OR inverter_max_charge_watts >= 0),
    CONSTRAINT chk_sbs_inverter_discharge CHECK (inverter_max_discharge_watts IS NULL OR inverter_max_discharge_watts >= 0),
    CONSTRAINT chk_sbs_grid_cap CHECK (grid_import_cap_watts IS NULL OR grid_import_cap_watts >= 0),
    CONSTRAINT chk_sbs_freshness CHECK (
        meter_freshness IN ('FRESH', 'STALE', 'MISSING')
        AND pv_freshness IN ('FRESH', 'STALE', 'MISSING')
        AND battery_freshness IN ('FRESH', 'STALE', 'MISSING')
    ),
    CONSTRAINT chk_sbs_note CHECK (length(trim(note)) > 0)
);

CREATE INDEX idx_sbs_site_observed ON site_solar_bess_snapshots (site_id, observed_at DESC);

CREATE TABLE solar_bess_optimization_plans (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    site_id VARCHAR(64) NOT NULL REFERENCES sites(id),
    snapshot_id VARCHAR(64) NOT NULL REFERENCES site_solar_bess_snapshots(id),
    status VARCHAR(32) NOT NULL,
    target_battery_power_watts INT NOT NULL,
    expected_grid_import_watts INT NOT NULL,
    respects_battery_bounds BOOLEAN NOT NULL,
    respects_inverter_limits BOOLEAN NOT NULL,
    respects_grid_import_cap BOOLEAN NOT NULL,
    live_dispatch_authorized BOOLEAN NOT NULL DEFAULT FALSE,
    rationale TEXT NOT NULL,
    version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_sbp_import CHECK (expected_grid_import_watts >= 0),
    CONSTRAINT chk_sbp_version CHECK (version >= 1),
    CONSTRAINT chk_sbp_dispatch_gate CHECK (live_dispatch_authorized = FALSE),
    CONSTRAINT chk_sbp_status CHECK (status IN (
        'DRAFT',
        'SAFE_FALLBACK',
        'OPTIMIZED_SHADOW',
        'REJECTED',
        'SUPERSEDED',
        'CANCELED'
    )),
    CONSTRAINT chk_sbp_rationale CHECK (length(trim(rationale)) > 0)
);

CREATE INDEX idx_sbp_site_status ON solar_bess_optimization_plans (site_id, status, created_at DESC);

COMMENT ON TABLE site_solar_bess_snapshots IS
    'ENR-03 meter/PV/BESS snapshots; safe_fallback when telemetry missing/stale.';
COMMENT ON TABLE solar_bess_optimization_plans IS
    'ENR-03 shadow optimization plans; live_dispatch_authorized always false.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE site_solar_bess_snapshots TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE site_solar_bess_snapshots FROM voltgrid_station_runtime;
        GRANT SELECT, INSERT, UPDATE ON TABLE solar_bess_optimization_plans TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE solar_bess_optimization_plans FROM voltgrid_station_runtime;
    END IF;
END
$$;
