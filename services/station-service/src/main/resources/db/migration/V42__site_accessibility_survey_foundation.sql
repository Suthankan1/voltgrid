-- DRV-11: verified accessibility attributes for discovery.
-- UNKNOWN is explicit; never infer wheelchair/parking/reach from photos or charger type.

CREATE TABLE site_accessibility_surveys (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    site_id VARCHAR(64) NOT NULL REFERENCES sites(id),
    survey_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(128) NOT NULL,
    surveyed_by VARCHAR(255) NOT NULL,
    wheelchair_access VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',
    accessible_parking VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',
    connector_reach VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',
    approach_path VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',
    lighting VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',
    assistance_available VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',
    notes TEXT,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_a11y_source CHECK (length(trim(source)) > 0),
    CONSTRAINT chk_a11y_surveyed_by CHECK (length(trim(surveyed_by)) > 0),
    CONSTRAINT chk_a11y_wheelchair CHECK (wheelchair_access IN ('UNKNOWN', 'VERIFIED_YES', 'VERIFIED_NO')),
    CONSTRAINT chk_a11y_parking CHECK (accessible_parking IN ('UNKNOWN', 'VERIFIED_YES', 'VERIFIED_NO')),
    CONSTRAINT chk_a11y_reach CHECK (connector_reach IN ('UNKNOWN', 'VERIFIED_YES', 'VERIFIED_NO')),
    CONSTRAINT chk_a11y_approach CHECK (approach_path IN ('UNKNOWN', 'VERIFIED_YES', 'VERIFIED_NO')),
    CONSTRAINT chk_a11y_lighting CHECK (lighting IN ('UNKNOWN', 'VERIFIED_YES', 'VERIFIED_NO')),
    CONSTRAINT chk_a11y_assistance CHECK (assistance_available IN ('UNKNOWN', 'VERIFIED_YES', 'VERIFIED_NO')),
    CONSTRAINT chk_a11y_status CHECK (status IN ('ACTIVE', 'SUPERSEDED', 'DISPUTED'))
);

CREATE INDEX idx_a11y_surveys_site ON site_accessibility_surveys (site_id, survey_at DESC);
CREATE INDEX idx_a11y_surveys_org_status ON site_accessibility_surveys (organization_id, status);

COMMENT ON TABLE site_accessibility_surveys IS
    'DRV-11 site accessibility surveys; UNKNOWN must not be inferred as yes/no.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE site_accessibility_surveys TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE site_accessibility_surveys FROM voltgrid_station_runtime;
    END IF;
END
$$;
