# Maintenance anomaly alert traversal

AUD-NEW-011 adds `maintenanceAnomalyAlertConnection(organizationId, first, after)` to Operations GraphQL. Request `nodes` and `pageInfo { endCursor hasNextPage }`. The default page contains up to 20 alerts. Set `first` to an integer from 1 to 50. When `hasNextPage` is true, pass the returned `endCursor` as `after`. The legacy `maintenanceAnomalyAlerts` field returns the earliest 50 alerts.

The connection checks the active organization and its `MAINTENANCE_READ` permission. Alerts sort by creation time ascending, then ID ascending. A human review updates the review status and time while preserving the alert’s place in that order. Each page reflects committed rows. A new alert after the boundary can appear on the next page. Restart traversal to see a new alert at or before the boundary. The page exposes the existing shadow alert view. Human review uses the existing review mutation and permission. Automated shutdown stays disabled.

Use the same 32-byte Base64 `OPERATIONS_TICKET_CURSOR_KEY` on each replica. A cursor authenticates the field, organization, timestamp and ID. An authorized request with no configured key returns `MAINTENANCE_ALERT_CURSOR_UNCONFIGURED`. Rotating the key invalidates outstanding cursors.

## PostgreSQL 18.6 query plans

The fixture contains 200,000 synthetic alerts across four equally sized tenants. Three tenants have a distinct timestamp for every row. One tenant has bursts of up to 500 alerts per timestamp. Each query selected full rows and requested 51 to detect the next page. The before and after plans used the same data and default planner settings.

| Request | V12 indexes | With V17 on organization, creation time and ID |
| --- | --- | --- |
| Distinct timestamps, first page | 9 shared hits, 0.037 ms | 5 shared hits and 3 reads, 0.038 ms |
| Distinct timestamps, deep page | 9 shared hits, 0.065 ms | 6 shared hits and 3 reads, 0.071 ms |
| Tied timestamps, first page | 47 shared hits, 0.335 ms | 6 shared hits and 2 reads, 0.025 ms |
| Tied timestamps, deep page | 49 shared hits, 0.285 ms | 7 shared hits and 2 reads, 0.064 ms |

The V12 organization index supplied timestamp order, followed by an incremental sort on ID. The tied first page read 500 rows to serve 51. On the deep page PostgreSQL filtered out 376 rows at the boundary. With V17 all four plans used an ordered index scan returning 51 rows directly. Sparse-page times were similar in these single local measurements. The benefit measured for bursts comes with extra index storage and write work. Schedule the ordinary V17 index build with concurrent writers in mind.

Apply `V12__predictive_maintenance_foundation.sql` to a disposable PostgreSQL database. Seed the table and refresh its statistics.

```sql
INSERT INTO maintenance_anomaly_alerts (id, organization_id, station_id, rule_code, severity, evidence, created_at)
SELECT 'alert-' || lpad(n::text, 6, '0'), 'tenant-' || n%4, 'station-' || n%997, 'STALE_TELEMETRY_BURST', 'MEDIUM', 'synthetic telemetry observation',
       timestamptz '2026-01-01' + (CASE WHEN n%4 = 0 THEN n/2000 ELSE n/4 END) * interval '1 millisecond'
FROM generate_series(1, 200000) n;
ANALYZE maintenance_anomaly_alerts;
```

Run the four queries before and after applying `V17__maintenance_anomaly_alert_cursor_index.sql`.

```sql
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM maintenance_anomaly_alerts WHERE organization_id='tenant-1' ORDER BY created_at, id LIMIT 51;
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM maintenance_anomaly_alerts WHERE organization_id='tenant-1' AND (created_at,id)>('2026-01-01 00:00:40Z','alert-160001') ORDER BY created_at,id LIMIT 51;
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM maintenance_anomaly_alerts WHERE organization_id='tenant-0' ORDER BY created_at, id LIMIT 51;
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM maintenance_anomaly_alerts WHERE organization_id='tenant-0' AND (created_at,id)>('2026-01-01 00:00:00.080Z','alert-161500') ORDER BY created_at,id LIMIT 51;
```
