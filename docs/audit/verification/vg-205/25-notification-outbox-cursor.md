# Notification outbox traversal

AUD-NEW-011 adds `notificationOutboxConnection(organizationId, first, after)` to Operations GraphQL. It returns `nodes` and `pageInfo { endCursor hasNextPage }`. Omit `first` for 20 rows or request 1–50. Pass the last page’s `endCursor` as `after` to continue. The legacy `notificationOutbox` field still returns the first 50 entries.

The connection requires the active tenant’s `NOTIFICATION_READ` permission and returns the same redacted entry view and paid-provider gates as the legacy list. Each request sees currently committed entries ordered by creation time descending, then ID ascending. Delivery changes preserve the creation time and ID. Newly committed entries ahead of the cursor appear on restarting at page one. Entries behind the boundary remain eligible on the next page.

All replicas use the existing 32-byte Base64 `OPERATIONS_TICKET_CURSOR_KEY`. Ticket and notification cursors authenticate distinct versioned field domains and the authorized organization. The ticket cursor wire format stays compatible. A missing key produces `NOTIFICATION_OUTBOX_CURSOR_UNCONFIGURED` for authorized callers of the new field. Key rotation invalidates outstanding cursors.

## PostgreSQL 18.6 evidence

A disposable database used the V9 notification schema with 200,000 synthetic notices across four tenants, 50,000 per tenant. Rows shared creation timestamps in groups of 2,000. The queries selected full rows and requested 51 to detect a subsequent page. Both measurements used the same data with default planner settings.

| Request | V9 indexes | With V16 on organization, creation time descending, ID ascending |
| --- | --- | --- |
| First page | Tenant/status bitmap scan of 50,000 index entries and parallel top-N sorts. 3,932 shared hits, 10.514 ms. | Ordered index scan. 6 shared hits and 3 reads, 0.052 ms. |
| Deep page within a tied timestamp | Primary-key scan for the tie branch and tenant/status bitmap scan with a top-N sort for older rows. 415 shared hits, 1.492 ms. | Both ranges used the V16 index. 9 shared hits and 3 reads, 0.170 ms. |

These are single local measurements. Apply Operations V16 ahead of using the paginated field. On a busy deployed table plan for the ordinary index build’s effect on concurrent writers.

On an isolated PostgreSQL database apply `V9__notification_outbox_foundation.sql`, then seed and analyze the table.

```sql
INSERT INTO notification_outbox (id,organization_id,recipient_subject_id,channel,event_type,idempotency_key,locale,template_key,payload_redacted,status,created_at,updated_at)
SELECT 'notice-'||lpad(n::text,6,'0'), 'tenant-'||(n%4), 'synthetic-recipient', 'EMAIL', 'SUPPORT_UPDATE', n::text, 'en', 'support', '{}',
       (ARRAY['QUEUED','SENT_LOCAL','FAILED','SKIPPED_OPT_OUT'])[(n/4)%4+1],
       timestamptz '2026-01-01' + (n/2000) * interval '1 second', timestamptz '2026-01-02'
FROM generate_series(1,200000) n;
ANALYZE notification_outbox;
```

Run both plans before and after applying `V16__notification_outbox_cursor_index.sql`.

```sql
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM notification_outbox WHERE organization_id='tenant-0' ORDER BY created_at DESC,id ASC LIMIT 51;
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM (
 (SELECT * FROM notification_outbox WHERE organization_id='tenant-0' AND created_at='2026-01-01 00:00:10Z' AND id>'notice-021500' ORDER BY id ASC LIMIT 51)
 UNION ALL
 (SELECT * FROM notification_outbox WHERE organization_id='tenant-0' AND created_at<'2026-01-01 00:00:10Z' ORDER BY created_at DESC,id ASC LIMIT 51)
) page ORDER BY created_at DESC,id ASC LIMIT 51;
```
