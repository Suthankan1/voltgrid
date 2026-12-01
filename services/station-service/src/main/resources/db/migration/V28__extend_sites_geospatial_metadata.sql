-- CORE-02: optional geospatial / site metadata. Unknown remains NULL — do not invent coordinates.

ALTER TABLE sites
    ADD COLUMN latitude NUMERIC(9, 6),
    ADD COLUMN longitude NUMERIC(9, 6),
    ADD COLUMN coordinate_source VARCHAR(64),
    ADD COLUMN coordinates_verified_at TIMESTAMPTZ,
    ADD COLUMN timezone VARCHAR(64),
    ADD COLUMN entrance_instructions TEXT,
    ADD COLUMN amenities_json TEXT,
    ADD COLUMN accessibility_status VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',
    ADD COLUMN metadata_version INTEGER NOT NULL DEFAULT 1;

ALTER TABLE sites
    ADD CONSTRAINT chk_sites_latitude_range
        CHECK (latitude IS NULL OR (latitude >= -90 AND latitude <= 90)),
    ADD CONSTRAINT chk_sites_longitude_range
        CHECK (longitude IS NULL OR (longitude >= -180 AND longitude <= 180)),
    ADD CONSTRAINT chk_sites_coordinates_pair
        CHECK (
            (latitude IS NULL AND longitude IS NULL)
            OR (latitude IS NOT NULL AND longitude IS NOT NULL)
        ),
    ADD CONSTRAINT chk_sites_accessibility_status
        CHECK (accessibility_status IN ('UNKNOWN', 'VERIFIED', 'NOT_APPLICABLE')),
    ADD CONSTRAINT chk_sites_metadata_version_positive
        CHECK (metadata_version >= 1);

COMMENT ON COLUMN sites.latitude IS 'WGS84 latitude; NULL means unknown (CORE-02).';
COMMENT ON COLUMN sites.longitude IS 'WGS84 longitude; NULL means unknown (CORE-02).';
COMMENT ON COLUMN sites.accessibility_status IS 'UNKNOWN until survey-verified; never infer.';
