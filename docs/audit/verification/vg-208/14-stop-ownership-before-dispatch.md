# VG-208 — Stop ownership before dispatch

- **Refs**: [#10](https://github.com/Suthankan1/voltgrid/issues/10), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only
- **Closes residual from** [04-transaction-event-correlation.md](04-transaction-event-correlation.md): stop ownership before dispatch

## Change

`StationCommandService.requestStopTransaction` refuses to persist or wire-dispatch a `RequestStopTransaction` unless the station owns the OCPP transaction:

1. **ACTIVE** `charging_transactions` row for `(stationId, transactionId)` (pessimistic lock), or
2. An **ACCEPTED/OBSERVED** `RequestStartTransaction` on the same station that already recorded that `transactionId` (Accepted-before-Started path).

Ended / unknown / unowned IDs throw `IllegalArgumentException` with **zero** outbound CALLs and no dispatch row. Active ownership also copies `evseId` onto the stop command for connector context.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=StationCommandStopOwnershipIntegrationTests,StationCommandLifecycleIntegrationTests test
```

| Cell | Status |
| --- | --- |
| Unknown tx rejected before wire | PASSED |
| Ended tx rejected before wire | PASSED |
| Active tx allows stop + EVSE copy | PASSED |
| Accepted remote-start ownership allows stop | PASSED |

## Not claimed

- Database-enforced remoteStartId allocator sequence.
- Physical charger acceptance / #10 closure.
