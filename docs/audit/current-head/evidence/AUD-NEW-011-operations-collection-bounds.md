# AUD-NEW-011 — Operations GraphQL collection bounds

**Finding** R-010

**Base** `d4dcd1060f05f7c3322e4ba9adec8bcd9c6043ef`

| Collection | Maximum | Source and ordering |
|---|---:|---|
| `operationalTickets` | 50 | SQL limit, updated time descending, ID ascending for ties |
| `notificationOutbox` | 50 | SQL limit, creation time descending, ID ascending for ties |
| `slaMetrics` | 50 | SQL limit, computation time ascending, ID ascending for ties |
| `maintenanceAnomalyAlerts` | 50 | SQL limit, creation time ascending, ID ascending for ties |
| `fraudRiskQueue` | 50 | Default 20, clamp to 1–50; SQL page ordered by creation time and ID |
| `stationStatuses` | 100 | Default 20, strict 1–100 validation and station ID cursor order |

Every collection now contributes its effective row bound to the GraphQL complexity budget. The 50-row cap lets the existing Operator Web queries request their full field sets within that budget. Operator Web labels the four capped results and distinguishes counts in the returned list from organization totals.

The HTTP and PostgreSQL tests exercise more rows than each cap, tied timestamps, tenant filtering, and combined query complexity. The four capped lists expose one slice. Browsing rows outside the slice requires a pagination task. Ticket, outbox, and SLA indexes have intervening columns before the sort timestamp, so the SQL limit bounds rows returned and materialized while a large-tenant query can still scan or sort additional rows. Index and query-plan work remains under ENG-205-05 and ENG-205-12.

Local verification passed all 169 Operations Service tests with `mvn -o -f services/operations-service/pom.xml clean test` and all 449 Operator Web tests with `pnpm test`. TypeScript and lint on the changed Operator Web files also passed.

## Batch 001 traversal verification

The four follow-up connections extend the ticket pagination delivered by #513. Each requires the caller's current tenant permission. Each fetches up to 51 rows at the maximum page size of 50 so the service can report a next page without counting the collection. The previous list fields retain their original bounds and semantics.

| Collection | Live traversal contract |
| --- | --- |
| Operational tickets | Sort by update time descending, then ID ascending. Updates can move a row before the boundary. Restart at the first page to see newer results. |
| Notification outbox | Sort by creation time descending, then ID ascending. A delivery state change preserves the row position. |
| Maintenance anomaly alerts | Sort by creation time and ID ascending. Reviews preserve the row position. |
| SLA metrics | Sort by computation time and ID ascending. A recomputed metric can reappear after the boundary. Use its ID to replace an earlier copy when combining snapshots. |
| Fraud risk queue | Sort queued flags by creation time and ID ascending. Reviews remove rows from the queue, and a cursor keeps its original boundary. |
| Station statuses | Keep the existing station-ID keyset cursor and 1–100 page size. For tenant queries, the anchor must still belong to the authorized tenant. Deleted or transferred anchors require restarting. Offset cursors are rejected. Status changes do not affect station ID order and can change which rows match a filter. |

The five connection cursors are signed and bound to their field and organization. The legacy station cursor remains a station ID position with an active tenant anchor check. Existing station cursor links continue when the anchor remains in the tenant. Test coverage inserts and updates committed rows between requests. Traversal reflects the current committed collection, so it does not hold a cross-page snapshot.

### PostgreSQL plans

Repeated the query fixtures in [ticket](../../verification/vg-205/24-operational-ticket-cursor.md), [outbox](../../verification/vg-205/25-notification-outbox-cursor.md), [maintenance](../../verification/vg-205/26-maintenance-anomaly-alert-cursor.md), [SLA](../../verification/vg-205/27-sla-metric-cursor.md), and [fraud](../../verification/vg-205/28-fraud-risk-queue-cursor.md) evidence on PostgreSQL 18.6. Each fixture had 200,000 rows across four tenants. All 16 first/deep and tied/sparse query shapes returned the expected 51 candidates before and after indexing. The table shows shared hits plus reads, with ranges reflecting the documented query shapes on a single local pass.

| Collection | Before | With cursor index |
| --- | ---: | ---: |
| Tickets | 427–4,123 | 9–12 |
| Notification outbox | 415–3,932 | 9–12 |
| Maintenance alerts | 18–58 | 8–9 |
| SLA metrics | 822–3,588 | 7–9 |
| Fraud risk queue | 31–201 | 22–23 |

A separate station fixture used 200,000 rows across four tenants. About one in 101 rows was `OFFLINE`. The pre-existing primary index served both unfiltered pages at 10 shared blocks. Before V20 the filtered first and deep pages used the status index and filtered out 303 rows from other tenants to return 101. They used 410 and 411 shared blocks and took 0.501 and 0.624 ms. With the tenant, status and station-ID index, both filtered pages used 104 shared blocks, filtered out zero rows and took 0.300 and 0.279 ms. The unfiltered plans still used 10 blocks. These measurements justify the added index for the filtered query. Account for the normal index-building lock on an existing table.

To reproduce the station comparison, apply migrations V1, V3–V7 in a disposable database, seed and analyze the station projection, then run the queries before and after V20.

```sql
INSERT INTO station_status_projections (
    station_id, organization_id, current_status, last_event_id, status_changed_at, updated_at
)
SELECT 'station-' || lpad(n::text, 6, '0'), 'tenant-' || (n % 4),
       CASE WHEN n % 101 = 0 THEN 'OFFLINE' ELSE 'ONLINE' END,
       md5(n::text)::uuid, clock_timestamp(), clock_timestamp()
FROM generate_series(1, 200000) n;
ANALYZE station_status_projections;

EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM station_status_projections
WHERE organization_id = 'tenant-0' AND current_status = 'OFFLINE'
ORDER BY station_id LIMIT 101;

EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM station_status_projections
WHERE organization_id = 'tenant-0' AND current_status = 'OFFLINE' AND station_id > 'station-135000'
ORDER BY station_id LIMIT 101;
```

The production deployment order is Operations migrations V16–V20, Operations API, then Operator Web. Existing tenant cursor links remain compatible when signed with the same key. The new Operator navigation falls back to a labeled first-page-only list when the API or cursor key is unavailable.

Local verification passed 198 Operations Service tests, 464 Operator Web tests, and 12 authenticated Chromium pagination cases, with zero failures or skips. Run `./mvnw -B --no-transfer-progress test -Dsurefire.useFile=true -Dmaven.test.redirectTestOutputToFile=true` from `services/operations-service`. From `apps/operator-web`, run `pnpm test`, `pnpm exec tsc --noEmit`, and `pnpm build`. With the isolated Keycloak fixture and a production build, run `pnpm exec playwright test --project=chromium 'e2e/.*pagination.*'`.
