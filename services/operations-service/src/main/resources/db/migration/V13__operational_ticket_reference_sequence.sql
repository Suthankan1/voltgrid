CREATE SEQUENCE operational_ticket_reference_seq AS BIGINT NO CYCLE;

-- Serialize the seed with ticket writes so all committed legacy references are included.
LOCK TABLE operational_tickets IN SHARE MODE;

-- Legacy counters were global within each process. Seed above the highest suffix
-- in the generated format across all tenants. Imported out-of-range values cannot
-- collide with a BIGINT sequence.
WITH legacy_references AS (
    SELECT substring(reference_code FROM '^VG-T-[A-Z0-9]{0,8}-([0-9]{6,19})$')::numeric AS reference_number
    FROM operational_tickets
)
SELECT setval('operational_ticket_reference_seq',
              coalesce(max(reference_number)::bigint, 1),
              max(reference_number) IS NOT NULL)
FROM legacy_references
WHERE reference_number BETWEEN 1 AND 9223372036854775807;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_operations_runtime') THEN
        GRANT USAGE ON SEQUENCE operational_ticket_reference_seq TO voltgrid_operations_runtime;
    END IF;
END
$$;
