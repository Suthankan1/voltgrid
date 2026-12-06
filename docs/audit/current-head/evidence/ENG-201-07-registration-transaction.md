# ENG-201-07 — Registration transaction boundary

**Task:** ENG-201-07 / [#576](https://github.com/Suthankan1/voltgrid/issues/576)
**Observation UTC:** 2026-12-06T05:55:00Z
**Audited main:** `92ae26d3e81b3fb4468ea0365a5b9d1817d961e6`
**Classification:** VERIFY → ALREADY_VERIFIED (added real PostgreSQL rollback/retry IT)

## Acceptance

Prove station registration cannot partially persist related state when a later write fails; retry succeeds without duplicate/partial data.

## Source

- `StationRegistrationService.register` — `@Transactional`; insert-or-conflict fencing.
- `StationGraphQlController.registerStation` — same outer `@Transactional`; station insert then SUCCESS `AdministrativeAuditService.recordEvent` (REQUIRED, joins outer tx). Registration does not emit outbox events.

## Tests

| Suite | Counts |
| --- | --- |
| `StationRegistrationTransactionIntegrationTests` (new) | 2/0/0 |
| `StationRegistrationServiceTests` | 4/0/0 |

```sh
cd services/station-service
./mvnw -Dtest=StationRegistrationTransactionIntegrationTests,StationRegistrationServiceTests test
```

New IT drives the production GraphQL `registerStation` mutation (Spring-proxied `StationGraphQlController.registerStation` `@Transactional` boundary) via `HttpGraphQlTester`. Forces later SUCCESS audit failure with a temporary CHECK on `administrative_audit_events`, asserts zero station/audit rows, drops constraint, retries the mutation, asserts single OFFLINE station + single SUCCESS audit with org ownership.

Codex P2 addressed: no test-created outer `TransactionTemplate` composing register+audit manually.

## Limitations

- Shared tracker deferred to exclusive writer / post-merge reconciliation.
- Temporary CHECK uses unique per-run station IDs (audit table is append-only).
