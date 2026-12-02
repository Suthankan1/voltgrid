# SLA metric traversal

AUD-NEW-011 adds `slaMetricConnection(organizationId, first, after)` to Operations GraphQL. Request `nodes` and `pageInfo { endCursor hasNextPage }`. The default page contains up to 20 metrics. Set `first` to an integer from 1 to 50. If `hasNextPage` is true, supply `endCursor` as the next request’s `after`. The legacy `slaMetrics` field returns the earliest 50 computations.

The connection requires `SLA_READ` for the active organization. Metrics sort by `computedAt` ascending, then ID ascending. Each page reads the currently committed computations. Recomputing a window and metric type preserves its ID and updates its computation time. A metric already seen can appear again if its new position follows the cursor. A metric moved to or before the saved boundary is visible from the first page. Consumers combining pages can use the ID to replace an older result for the same metric. An issued cursor keeps its original position even when the boundary row moves.

Public uptime claims remain disabled. A zero denominator produces a null ratio and an insufficient-data result. The connection uses the same metric view and the existing computation permissions. Replicas use the existing 32-byte Base64 `OPERATIONS_TICKET_CURSOR_KEY`. The signed cursor authenticates the field and organization as well as the computation timestamp and ID. For an authorized caller a missing key returns `SLA_METRIC_CURSOR_UNCONFIGURED`. Rotation invalidates outstanding cursors.

## PostgreSQL 18.6 query plans

The fixture stores four metric types per observation window across 50,000 windows and four equally sized tenants, for a total of 200,000 metrics. Three tenants use distinct computation times and one has batches of up to 500 simultaneous computations. All queries selected full rows, requested 51 and used default planner settings.

| Query | V11 indexes | With V18 on organization, computation time and ID |
| --- | --- | --- |
| Distinct timestamps, first page | 3,588 shared hits, 7.973 ms | 4 shared hits and 3 reads, 0.064 ms |
| Distinct timestamps, deep page | 816 shared hits, 2.037 ms | 6 shared hits and 3 reads, 0.062 ms |
| Tied timestamps, first page | 3,588 shared hits, 7.293 ms | 5 shared hits and 2 reads, 0.045 ms |
| Tied timestamps, deep page | 3,528 shared hits, 6.966 ms | 6 shared hits and 2 reads, 0.087 ms |

The V11 organization index groups by metric type before computation time. The sparse deep-page plan read 10,000 entries through a bitmap index scan and then sorted. The other three plans used parallel sequential scans and top-N sorts. With V18 all four requests used an ordered index scan that returned 51 rows directly. These are single local measurements. Budget for index storage and updates on recomputation, and schedule the ordinary index build with concurrent writers in mind.

Apply `V11__sla_reliability_analytics_foundation.sql` in a disposable PostgreSQL database, then seed and analyze the data.

```sql
INSERT INTO sla_observation_windows (id,organization_id,scope_type,window_start,window_end)
SELECT 'win-'||n, 'tenant-'||(n%4), 'TENANT',
       timestamptz '2025-01-01' + (n/4)*interval '1 hour',
       timestamptz '2025-01-01' + (n/4+1)*interval '1 hour'
FROM generate_series(1,50000) n;
INSERT INTO sla_metric_snapshots (id,organization_id,window_id,metric_type,provenance,computed_at)
SELECT 'metric-'||lpad(n::text,6,'0'), 'tenant-'||(n%4), 'win-'||((n-1)%50000+1),
       (ARRAY['AVAILABILITY','SUCCESSFUL_START_RATIO','STALE_RATE','MTTR_SECONDS'])[(n-1)/50000+1],
       'synthetic window aggregate',
       timestamptz '2026-01-01' + (CASE WHEN n%4=0 THEN n/2000 ELSE n/4 END)*interval '1 millisecond'
FROM generate_series(1,200000) n;
ANALYZE sla_metric_snapshots;
```

Run these four plans before and after applying `V18__sla_metric_cursor_index.sql`.

```sql
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM sla_metric_snapshots WHERE organization_id='tenant-1' ORDER BY computed_at,id LIMIT 51;
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM sla_metric_snapshots WHERE organization_id='tenant-1' AND (computed_at,id)>('2026-01-01 00:00:40Z','metric-160001') ORDER BY computed_at,id LIMIT 51;
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM sla_metric_snapshots WHERE organization_id='tenant-0' ORDER BY computed_at,id LIMIT 51;
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM sla_metric_snapshots WHERE organization_id='tenant-0' AND (computed_at,id)>('2026-01-01 00:00:00.080Z','metric-161500') ORDER BY computed_at,id LIMIT 51;
```
