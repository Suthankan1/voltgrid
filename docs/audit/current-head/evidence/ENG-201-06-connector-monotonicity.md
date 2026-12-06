# ENG-201-06 — Connector timestamp monotonicity and ties

**Task:** ENG-201-06 / [#575](https://github.com/Suthankan1/voltgrid/issues/575)
**Observation UTC:** 2026-12-06T05:45:00Z
**Audited main:** `92ae26d3e81b3fb4468ea0365a5b9d1817d961e6`
**Tested content tip:** `f608dec055f7df61e227cc9c85f38592bac3b41b` / tree `741e6790ecdfa3530dbefefc137e77e29c6b7277` (evidence-doc commits may trail; PR head is authoritative)
**Classification:** VERIFY → ALREADY_VERIFIED (added newer-overwrite unit)

## Acceptance

Older/equal/newer status timestamps with deterministic tie-breaking; rejected stale update leaves persisted state intact; connectors isolated.

## Source / tie-break contract

`StationConnectorStatusService.updateStatus`: if existing `statusUpdatedAt != null` and incoming `!isAfter(existing)` → **no-op** (older **and equal** rejected; keep existing = deterministic tie). Strictly newer overwrites.

## Tests executed

| Suite | Counts |
| --- | --- |
| `StationConnectorStatusServiceTests` | 5/0/0 (added `shouldOverwriteExistingConnectorWhenTimestampIsStrictlyNewer`) |
| `StationConnectorOptimisticLockIntegrationTests` | (row-version concurrency; included in aggregate when run) |

```sh
./mvnw -Dtest=StationConnectorStatusServiceTests,StationConnectorOptimisticLockIntegrationTests test
```

## Limitations

- Write-path monotonicity is unit-proven; freshness GraphQL evaluator is read-only display policy (not conflated).
- Dedicated PG IT for out-of-order timestamp races not added (optimistic-lock IT covers version races).
- Ledger deferred to exclusive writer #1181.
