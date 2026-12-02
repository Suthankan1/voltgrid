# Operations ticket traversal

Refs #7 and #35. The new GraphQL field is `operationalTicketConnection(organizationId, first, after)` and requires the current tenant’s `TICKET_READ` permission. It returns `nodes` and `pageInfo { endCursor hasNextPage }`. Request the next page by passing the previous end cursor as `after`. The default page size is 20. The server accepts 1–50. The legacy `operationalTickets` query still returns its original list. Operator Web uses the new connection and retains a labeled first-page-only legacy view when the cursor key is unconfigured. A shared deep link can return to its immediate predecessor. Browser history preserves earlier pages in the same tab.

Each request reads current committed rows in descending update time and ascending ID order. The cursor stores the original boundary, including PostgreSQL timestamp precision. An updated or newly inserted ticket sorting ahead of the boundary appears when restarting at page one. A record deleted between requests disappears. Tied update times continue from the last ID. This gives live triage traversal without holding a database transaction across requests.

## Configuration and rollout

Configure the same independent 32-byte Base64 key in `OPERATIONS_TICKET_CURSOR_KEY` on every Operations replica. For a local Compose session, run `export OPERATIONS_TICKET_CURSOR_KEY="$(openssl rand -base64 32)"` in the shell starting the stack. For production, inject it through the deployment’s secret manager. Restrict read access to the Operations workload. HMAC-SHA256 binds the cursor to its field version and authorized organization. A missing key returns `TICKET_CURSOR_UNCONFIGURED` on the new field. A malformed key causes configuration validation to fail during startup.

Apply Operations V15 and deploy the updated Operations API before deploying the Operator Web consumer. It creates an index on the live ticket table. Allow for PostgreSQL’s ordinary index-creation write lock in the deployment window. Coordinate key rotations across replicas and restart traversal at the first page after rotation. Rolling back the application leaves the additive index available to the legacy query.

## PostgreSQL evidence

A disposable PostgreSQL 18.6 container ran `EXPLAIN (ANALYZE, BUFFERS)` on 200,000 synthetic tickets, 50,000 per tenant. Status varied within each tenant. Two thousand consecutive tickets shared each timestamp, exercising the ID tie-breaker. First page and deep page each requested 51 rows. The deep boundary was at second 10 of 100, partway through a timestamp tie.

| Query | Existing indexes | With V15 |
| --- | --- | --- |
| First page | Parallel bitmap scan and top-N sort, 4,123 shared blocks hit, 11.724 ms | Ordered index scan, six blocks hit and three read, 0.057 ms |
| Deep page | Existing primary/tenant indexes and top-N sort, 427 blocks hit, 1.926 ms | Both range seeks used the new index, nine blocks hit and three read, 0.117 ms |

The deep query fetches at most 51 candidates within the cursor’s timestamp and 51 from older timestamps. It then takes the first 51 in triage order. A single synthetic measurement supports this index for this query. Actual latency depends on data and cache state.

To reproduce on an empty disposable database, apply the existing V8 ticket migration, seed and analyze the following synthetic fixture, and compare the same queries before and after applying V15.

```sql
INSERT INTO operational_tickets(id,organization_id,reference_code,source,severity,status,subject,owner_subject_id,idempotency_key,created_at,updated_at)
SELECT 'ticket-'||lpad(n::text, 6, '0'), 'tenant-'||(n%4), n::text, 'OPERATOR_REPORT','MEDIUM',
       (ARRAY['OPEN','ASSIGNED','RESOLVED','CLOSED'])[1+(n/4)%4], 'Synthetic incident '||n, 'owner', n::text,
       timestamptz '2026-01-01', timestamptz '2026-01-01' + (n/2000) * interval '1 second'
FROM generate_series(1,200000) n;
ANALYZE operational_tickets;
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM operational_tickets WHERE organization_id='tenant-0' ORDER BY updated_at DESC,id ASC LIMIT 51;
EXPLAIN (ANALYZE, BUFFERS)
SELECT * FROM (
 (SELECT * FROM operational_tickets WHERE organization_id='tenant-0' AND updated_at='2026-01-01 00:00:10Z' AND id>'ticket-021500' ORDER BY id ASC LIMIT 51)
 UNION ALL
 (SELECT * FROM operational_tickets WHERE organization_id='tenant-0' AND updated_at<'2026-01-01 00:00:10Z' ORDER BY updated_at DESC,id ASC LIMIT 51)
) page ORDER BY updated_at DESC,id ASC LIMIT 51;
```

The HTTP acceptance suites cover bounded page sizes and complexity, tie traversal, empty and final pages, cross-tenant and malformed cursors, inserts and changes between requests, current ticket permissions and missing-key behavior. Run the following in `services/operations-service`.

```sh
./mvnw -Dtest=OperationsCollectionBoundsIntegrationTests,OperationsJwtHttpAcceptanceTests,OperationalTicketGraphQlControllerTests test
```
