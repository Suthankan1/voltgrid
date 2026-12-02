# VG-204 — Liveness offline emits positive status sequence

Dated 2026-12-02 (Asia/Colombo). Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #6).

Companion to sequenced projection fencing / equal-timestamp fail-closed: `StationLivenessService` previously saved offline stations via the short `ChargingStation` constructor (wiping `connectionGeneration` / `statusSequenceNumber`) and published `StationStatusChangedEvent` with `sequenceNumber=0`.

## Change

| Item | Delivery |
|---|---|
| Row lock + re-check | Candidate IDs from `findAll`, mutate only after `findByIdForUpdate` confirms still ONLINE+stale |
| Preserve fencing | Keep `connectionGeneration`; increment `statusSequenceNumber` |
| Emit-side sequence | Outbox event carries positive `sequenceNumber` matching persisted station |

## Tests

```bash
cd services/station-service
./mvnw -Dtest=StationLivenessServiceTests test
```

## Not claimed

- Closure of [#6](https://github.com/Suthankan1/voltgrid/issues/6) / [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Removing all legacy `sequenceNumber=0` event constructors (test/compat overloads)
- Freeze attestation / MSK apply
