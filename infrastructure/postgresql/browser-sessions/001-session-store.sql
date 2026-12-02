BEGIN;

CREATE SCHEMA voltgrid_bff;

CREATE TABLE voltgrid_bff.session_envelope (
    handle_hash bytea PRIMARY KEY CHECK (octet_length(handle_hash) = 32),
    expires_at timestamptz NOT NULL,
    revision bigint NOT NULL DEFAULT 1,
    key_id text NOT NULL CHECK (key_id ~ '^[A-Za-z0-9._-]{1,64}$'),
    ciphertext bytea NOT NULL CHECK (octet_length(ciphertext) BETWEEN 28 AND 65536)
);

CREATE INDEX session_envelope_expiry_idx
    ON voltgrid_bff.session_envelope (expires_at, handle_hash);

CREATE TABLE voltgrid_bff.session_grant (
    handle_hash bytea PRIMARY KEY
        REFERENCES voltgrid_bff.session_envelope (handle_hash) ON DELETE CASCADE
);

CREATE FUNCTION voltgrid_bff.issue_session(
    requested_handle bytea, ttl_seconds integer, encryption_key_id text, encrypted_session bytea
) RETURNS timestamptz
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog
AS $function$
DECLARE
    expiry timestamptz;
BEGIN
    IF current_setting('transaction_isolation') <> 'read committed' THEN
        RAISE EXCEPTION 'Session operations require read committed isolation' USING ERRCODE = '25000';
    END IF;
    IF ttl_seconds IS NULL OR ttl_seconds NOT BETWEEN 1 AND 28800 THEN
        RAISE EXCEPTION 'Invalid session lifetime' USING ERRCODE = '22023';
    END IF;

    -- Only issuance takes this transaction lock. Reads, rotation, and logout use
    -- per-record coordination. Each app uses a separate database.
    PERFORM pg_advisory_xact_lock(1471069081, 1);
    IF (SELECT count(*) FROM voltgrid_bff.session_envelope) >= 10000 THEN
        RAISE EXCEPTION 'Session store capacity exhausted' USING ERRCODE = '54000';
    END IF;

    expiry := clock_timestamp() + make_interval(secs => ttl_seconds);
    INSERT INTO voltgrid_bff.session_envelope (handle_hash, expires_at, key_id, ciphertext)
        VALUES (requested_handle, expiry, encryption_key_id, encrypted_session);
    INSERT INTO voltgrid_bff.session_grant (handle_hash) VALUES (requested_handle);
    RETURN expiry;
END;
$function$;

CREATE FUNCTION voltgrid_bff.read_session(requested_handle bytea)
RETURNS TABLE (expires_at timestamptz, revision bigint, key_id text, ciphertext bytea)
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog
AS $function$
BEGIN
    IF current_setting('transaction_isolation') <> 'read committed' THEN
        RAISE EXCEPTION 'Session operations require read committed isolation' USING ERRCODE = '25000';
    END IF;
    RETURN QUERY
    SELECT envelope.expires_at, envelope.revision, envelope.key_id, envelope.ciphertext
    FROM voltgrid_bff.session_envelope AS envelope
    JOIN voltgrid_bff.session_grant AS grant_row USING (handle_hash)
    WHERE handle_hash = requested_handle AND envelope.expires_at > clock_timestamp();
END;
$function$;

CREATE FUNCTION voltgrid_bff.lock_session(requested_handle bytea)
RETURNS TABLE (expires_at timestamptz, revision bigint, key_id text, ciphertext bytea)
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog
AS $function$
BEGIN
    -- Lock the envelope only. Read the grant after the lock is acquired so a
    -- refresh waiting on another connection observes a concurrent logout.
    PERFORM 1 FROM voltgrid_bff.session_envelope
    WHERE handle_hash = requested_handle
    FOR UPDATE;
    RETURN QUERY SELECT * FROM voltgrid_bff.read_session(requested_handle);
END;
$function$;

CREATE FUNCTION voltgrid_bff.rotate_envelope(
    requested_handle bytea, expected_revision bigint, encryption_key_id text, encrypted_session bytea
) RETURNS boolean
LANGUAGE sql VOLATILE SECURITY DEFINER SET search_path = pg_catalog
AS $function$
    WITH updated AS (
        UPDATE voltgrid_bff.session_envelope
        SET revision = revision + 1, key_id = encryption_key_id, ciphertext = encrypted_session
        WHERE handle_hash = requested_handle AND revision = expected_revision
          AND expires_at > clock_timestamp()
        RETURNING 1
    )
    SELECT EXISTS (SELECT 1 FROM updated);
$function$;

CREATE FUNCTION voltgrid_bff.revoke_grant(requested_handle bytea)
RETURNS boolean
LANGUAGE sql VOLATILE SECURITY DEFINER SET search_path = pg_catalog
AS $function$
    WITH revoked AS (
        DELETE FROM voltgrid_bff.session_grant WHERE handle_hash = requested_handle
        RETURNING 1
    )
    SELECT EXISTS (SELECT 1 FROM revoked);
$function$;

CREATE FUNCTION voltgrid_bff.take_revoked_envelope(requested_handle bytea)
RETURNS TABLE (revision bigint, key_id text, ciphertext bytea)
LANGUAGE sql VOLATILE SECURITY DEFINER SET search_path = pg_catalog
AS $function$
    DELETE FROM voltgrid_bff.session_envelope AS envelope
    WHERE envelope.handle_hash = requested_handle
      AND NOT EXISTS (
          SELECT 1 FROM voltgrid_bff.session_grant AS grant_row
          WHERE grant_row.handle_hash = requested_handle
      )
    RETURNING envelope.revision, envelope.key_id, envelope.ciphertext;
$function$;

CREATE FUNCTION voltgrid_bff.purge_expired_sessions()
RETURNS bigint
LANGUAGE sql VOLATILE SECURITY DEFINER SET search_path = pg_catalog
AS $function$
    WITH expired AS (
        SELECT handle_hash FROM voltgrid_bff.session_envelope
        WHERE expires_at <= statement_timestamp()
        ORDER BY expires_at, handle_hash
        LIMIT 100
        FOR UPDATE SKIP LOCKED
    ), deleted AS (
        DELETE FROM voltgrid_bff.session_envelope USING expired
        WHERE session_envelope.handle_hash = expired.handle_hash
        RETURNING 1
    )
    SELECT count(*) FROM deleted;
$function$;

REVOKE ALL ON SCHEMA voltgrid_bff FROM PUBLIC;
REVOKE ALL ON ALL FUNCTIONS IN SCHEMA voltgrid_bff FROM PUBLIC;

COMMIT;
