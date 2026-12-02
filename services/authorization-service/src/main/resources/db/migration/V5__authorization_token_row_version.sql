-- VG-205 selective optimistic lock for AUTH-01 token lifecycle updates.
-- AuthorizationTokenLifecycleService mutates managed entities in place (assign/revoke),
-- so JPA @Version is safe here (unlike station writers that rebuild detached rows).
ALTER TABLE authorization_tokens
    ADD COLUMN IF NOT EXISTS row_version BIGINT NOT NULL DEFAULT 0;
