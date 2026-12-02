-- VG-205 selective optimistic lock for charging_transactions.
-- JpaStationTransactionWriter loads the managed row before applyLifecycle,
-- so JPA @Version is safe (unlike charging_stations rebuild writers).
ALTER TABLE charging_transactions
    ADD COLUMN IF NOT EXISTS row_version BIGINT NOT NULL DEFAULT 0;
