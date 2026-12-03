# Fraud risk queue traversal

The legacy `fraudRiskQueue` field defaults to 20 and clamps `first` to 1–50. With 51 eligible flags, even repeated requests for 50 return the same first 50 until queue membership changes. `fraudRiskQueueConnection(organizationId, first, after)` adds forward browsing for the authorized tenant. Request `nodes` and `pageInfo { endCursor hasNextPage }`. The default page contains up to 20 queued flags. Set `first` to an integer from 1 to 50. When `hasNextPage` is true, pass `endCursor` as the next request’s `after`.

Each page selects currently `QUEUED` flags in creation time and ID order, both ascending. Human review retains the original creation time and ID but takes the flag out of the queue. A reviewed anchor’s cursor still marks its original position. A newly queued flag after the boundary is eligible for the next page. Restart from page one to see an insertion at or before the boundary.

The connection requires `FRAUD_READ` and uses the existing flag view with redacted evidence. Adverse actions remain disabled and manual review is required. Operations replicas use the existing 32-byte Base64 `OPERATIONS_TICKET_CURSOR_KEY`. The signature binds field, organization, creation time and ID. An authorized request with no configured key returns `FRAUD_RISK_QUEUE_CURSOR_UNCONFIGURED`. Key rotation invalidates outstanding cursors.

## PostgreSQL 18.6 query plans

The fixture stored 200,000 flags across four tenants with all five review statuses represented equally. It included 40,000 queued flags. Three tenants have distinct creation timestamps. The fourth has bursts of up to 500 queued flags sharing a timestamp. Each query fetched full rows with a limit of 51 under default planner settings.

| Query | V10 queue index | With partial V19 index on organization, creation time and ID |
| --- | --- | --- |
| Distinct timestamps, first page | 31 shared hits, 0.083 ms | 19 shared hits and 3 reads, 0.066 ms |
| Distinct timestamps, deep page | 24 shared hits, 0.083 ms | 21 shared hits and 2 reads, 0.073 ms |
| Tied timestamps, first page | 186 shared hits, 0.354 ms | 21 shared hits and 1 read, 0.024 ms |
| Tied timestamps, deep page | 192 shared hits, 0.384 ms | 21 shared hits and 2 reads, 0.069 ms |

V10 provides tenant, review status and creation time order. The first tied page had to read 500 rows and sort on ID, and the deep tied query discarded 376 boundary rows. V19 served all four pages with ordered index scans returning 51 rows directly. The partial index took 2,320 kB on this fixture. Inserts into the queue and transitions out of it incur index maintenance. Both queries specify the literal queue status so PostgreSQL can match the partial index even with bound tenant and cursor parameters. These are single local measurements. Schedule the ordinary index build with concurrent writers in mind.

Apply `V10__fraud_risk_review_foundation.sql` to a disposable PostgreSQL database, then seed the data.

```sql
INSERT INTO fraud_risk_rules (id,organization_id,rule_key,version,signal_type,explanation_template)
SELECT 'rule-'||n,'tenant-'||n,'manual-review',1,'DUPLICATE_PAYMENT','synthetic review'
FROM generate_series(0,3) n;
INSERT INTO fraud_risk_flags (id,organization_id,rule_id,signal_type,subject_type,subject_id,operation_ref,explanation,evidence_redacted,review_status,created_at)
SELECT 'flag-'||lpad(n::text,6,'0'),'tenant-'||(n%4),'rule-'||(n%4),'DUPLICATE_PAYMENT','PAYMENT',n::text,n::text,
       'synthetic manual review','{}',
       (ARRAY['QUEUED','IN_REVIEW','CONFIRMED','CLEARED','APPEALED'])[(n/4)%5+1],
       timestamptz '2026-01-01' + (CASE WHEN n%4=0 THEN n/10000 ELSE n/4 END)*interval '1 millisecond'
FROM generate_series(1,200000) n;
ANALYZE fraud_risk_flags;
```

Run the four plans before and after applying `V19__fraud_risk_queue_cursor_index.sql`.

```sql
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM fraud_risk_flags WHERE organization_id='tenant-1' AND review_status='QUEUED' ORDER BY created_at,id LIMIT 51;
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM fraud_risk_flags WHERE organization_id='tenant-1' AND review_status='QUEUED' AND (created_at,id)>('2026-01-01 00:00:40Z','flag-160001') ORDER BY created_at,id LIMIT 51;
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM fraud_risk_flags WHERE organization_id='tenant-0' AND review_status='QUEUED' ORDER BY created_at,id LIMIT 51;
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM fraud_risk_flags WHERE organization_id='tenant-0' AND review_status='QUEUED' AND (created_at,id)>('2026-01-01 00:00:00.016Z','flag-167500') ORDER BY created_at,id LIMIT 51;
```
