# VG-208 — Database-enforced remoteStartId allocator

- **Refs**: [#10](https://github.com/Suthankan1/voltgrid/issues/10), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only
- **Closes residual from** [04-transaction-event-correlation.md](04-transaction-event-correlation.md): database-enforced remote start ID allocation

## Change

- Flyway `V59__station_remote_start_id_allocator.sql` adds `station_remote_start_id_counters`.
- `StationRemoteStartIdAllocator` issues positive ints via atomic `INSERT ... ON CONFLICT ... RETURNING`.
- `StationCommandService.requestStartTransaction` no longer uses `ThreadLocalRandom`. Omitted caller ids come from the allocator inside the same DB transaction as command insert. Caller-supplied ids call `ensureAtLeast` so later auto ids stay above the manual value.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=StationRemoteStartIdAllocatorIntegrationTests,StationCommandDispatchRecoveryIntegrationTests,StationCommandLifecycleIntegrationTests test
```

| Cell | Status |
| --- | --- |
| Monotonic per-station auto ids | PASSED |
| Manual id advances floor for later auto | PASSED |
| Concurrent allocateNext uniqueness | PASSED |

## Not claimed

- AUTH-01 token-aware idempotency / revocation matrix.
- Physical charger acceptance / #10 closure.
