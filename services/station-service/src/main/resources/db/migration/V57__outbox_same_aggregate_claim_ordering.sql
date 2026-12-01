-- Support head-of-aggregate outbox claims used by findNextUnpublishedForUpdate.
-- Earlier unpublished siblings for the same aggregate_id must remain visible to
-- concurrent relays even when a prior row is locked (BUG-006 / VG-204).
CREATE INDEX IF NOT EXISTS idx_outbox_events_aggregate_unpublished
    ON outbox_events (aggregate_id, created_at, id)
    WHERE published_at IS NULL;
