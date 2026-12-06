# ENG-201-04 — Stale/offline transactional outbox publication

**Task:** ENG-201-04 / [#573](https://github.com/Suthankan1/voltgrid/issues/573)
**Observation UTC:** 2026-12-06T05:45:00Z
**Audited main:** `92ae26d3e81b3fb4468ea0365a5b9d1817d961e6`
**Tested content tip:** `f608dec055f7df61e227cc9c85f38592bac3b41b` / tree `741e6790ecdfa3530dbefefc137e77e29c6b7277` (evidence-doc commits may trail; PR head is authoritative)
**Classification:** VERIFY → ALREADY_VERIFIED (with added PG IT)

## Acceptance

Prove automatic stale/offline writes the same authoritative event path as explicit disconnect, with transactional state+outbox commit/rollback and fencing against fresher ownership.

## Source

- `StationLivenessService.markStaleStationsOffline` — `@Transactional`; `findByIdForUpdate` + recheck; OFFLINE save + `StationStatusOutboxWriter.save(StationStatusChangedEvent ONLINE→OFFLINE, seq+1)`; preserves `connectionGeneration`.
- `StationConnectivityService.markOffline*` — same writer/event type/sequence bump.
- `StationLivenessMonitor` — scheduled stale scan entry.

## Tests executed

| Suite | Counts |
| --- | --- |
| `StationLivenessOfflineOutboxIntegrationTests` (new) | 4/0/0 |
| `StationLivenessServiceTests` | 5/0/0 |
| `StationConnectivityOfflineOutboxIntegrationTests` | 2/0/0 |
| `StationConnectivityServiceTests` | 8/0/0 |

Commands (from `services/station-service`):

```sh
./mvnw -Dtest=StationLivenessOfflineOutboxIntegrationTests,StationLivenessServiceTests,StationConnectivityOfflineOutboxIntegrationTests,StationConnectivityServiceTests test
```

## New coverage

- Commit stale offline + unpublished outbox together (identity, generation, sequence).
- Side-by-side contract match vs explicit `markOffline` (event type, previous/current status, sequence).
- Fresh lastSeen under cutoff skipped (no mutation/outbox).
- Forced outbox CHECK failure rolls back station status/sequence/generation.

## Limitations

- Concurrent multi-instance stale-scan race is fenced at write by row lock+recheck (unit + IT skip path); dedicated concurrent stale-vs-heartbeat stress remains optional.
- Shared TASKS/CHECKPOINT deferred to exclusive tracker writer #1181 / post-merge reconciliation.
