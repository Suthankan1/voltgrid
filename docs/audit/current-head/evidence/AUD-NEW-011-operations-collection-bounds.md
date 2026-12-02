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
