BEGIN;

CREATE TABLE voltgrid_bff.login_transaction (
    handle_hash bytea PRIMARY KEY CHECK (octet_length(handle_hash) = 32),
    expires_at timestamptz NOT NULL,
    key_id text NOT NULL CHECK (key_id ~ '^[A-Za-z0-9._-]{1,64}$'),
    ciphertext bytea NOT NULL CHECK (octet_length(ciphertext) BETWEEN 28 AND 65536)
);

CREATE INDEX login_transaction_expiry_idx
    ON voltgrid_bff.login_transaction (expires_at, handle_hash);

CREATE FUNCTION voltgrid_bff.issue_login(
    requested_handle bytea, ttl_seconds integer, encryption_key_id text, encrypted_login bytea
) RETURNS timestamptz
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog
AS $function$
DECLARE
    expiry timestamptz;
BEGIN
    IF current_setting('transaction_isolation') <> 'read committed' THEN
        RAISE EXCEPTION 'Login operations require read committed isolation' USING ERRCODE = '25000';
    END IF;
    IF ttl_seconds IS NULL OR ttl_seconds NOT BETWEEN 1 AND 300 THEN
        RAISE EXCEPTION 'Invalid login lifetime' USING ERRCODE = '22023';
    END IF;

    PERFORM pg_advisory_xact_lock(1471069081, 2);
    WITH expired AS (
        SELECT handle_hash FROM voltgrid_bff.login_transaction
        WHERE expires_at <= clock_timestamp()
        ORDER BY expires_at, handle_hash
        LIMIT 100
        FOR UPDATE SKIP LOCKED
    )
    DELETE FROM voltgrid_bff.login_transaction USING expired
    WHERE login_transaction.handle_hash = expired.handle_hash;

    IF (SELECT count(*) FROM voltgrid_bff.login_transaction) >= 1000 THEN
        RAISE EXCEPTION 'Login store capacity exhausted' USING ERRCODE = '54000';
    END IF;

    expiry := clock_timestamp() + make_interval(secs => ttl_seconds);
    INSERT INTO voltgrid_bff.login_transaction (handle_hash, expires_at, key_id, ciphertext)
        VALUES (requested_handle, expiry, encryption_key_id, encrypted_login);
    RETURN expiry;
END;
$function$;

CREATE FUNCTION voltgrid_bff.take_login(requested_handle bytea)
RETURNS TABLE (expires_at timestamptz, key_id text, ciphertext bytea)
LANGUAGE sql VOLATILE SECURITY DEFINER SET search_path = pg_catalog
AS $function$
    WITH consumed AS (
        DELETE FROM voltgrid_bff.login_transaction WHERE handle_hash = requested_handle
        RETURNING login_transaction.expires_at, login_transaction.key_id, login_transaction.ciphertext
    )
    SELECT consumed.expires_at, consumed.key_id, consumed.ciphertext
    FROM consumed WHERE consumed.expires_at > clock_timestamp();
$function$;

REVOKE ALL ON FUNCTION voltgrid_bff.issue_login(bytea, integer, text, bytea) FROM PUBLIC;
REVOKE ALL ON FUNCTION voltgrid_bff.take_login(bytea) FROM PUBLIC;

COMMIT;
