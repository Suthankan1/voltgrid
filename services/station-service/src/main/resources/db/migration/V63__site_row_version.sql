-- VG-205 selective optimistic lock for sites.
-- GraphQL updateSiteGeospatial mutates SiteEntity in place (RMW), so JPA @Version
-- is safe. Domain metadataVersion remains for host/operator expected-version checks;
-- row_version covers concurrent Hibernate flushes. Stations stay excluded (rebuild writers).
ALTER TABLE sites
    ADD COLUMN IF NOT EXISTS row_version BIGINT NOT NULL DEFAULT 0;
