# VG-205 — Station connector selective optimistic lock

Dated 2026-12-02 (Asia/Colombo). Refs [#7](https://github.com/Suthankan1/voltgrid/issues/7) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #7).

DATA-004 residual for connectors: `JpaStationConnectorWriter` loads the managed row before applying status/capability, so JPA `@Version` is safe. Also fail-closes equal-timestamp status updates in `StationConnectorStatusService` (require strictly newer `statusUpdatedAt`).

## Change

| Item | Delivery |
|---|---|
| Flyway | `V65__station_connector_row_version.sql` |
| Entity | `@Version` on `StationConnectorEntity` |
| Status fence | Equal/older timestamps skipped |
| Evidence | Testcontainers optimistic-lock IT + unit status tests |

## Tests

```bash
cd services/station-service
./mvnw -Dtest=StationConnectorOptimisticLockIntegrationTests,StationConnectorStatusServiceTests test
```

## Not claimed

- `@Version` on `ChargingStationEntity` (rebuild writer)
- Closure of #7 / #64
- Freeze attestation
