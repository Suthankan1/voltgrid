# VG-205 — Reservation selective optimistic lock

Dated 2026-12-02 (Asia/Colombo). Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen [#7](https://github.com/Suthankan1/voltgrid/issues/7)).

Selective DATA-004 follow-up: `ReservationEntity` is mutated in place by `JpaReservationStore.save` (`replaceMutableState` on cancel/expire), so JPA `@Version` is safe. Stations remain excluded (detached rebuild writers). Numbered **23** because tip owns `21` (transaction) and open cells claim `19`/`20`/`22` (connector / credential / site).

## Change

| Item | Delivery |
|---|---|
| Flyway | `V64__reservation_row_version.sql` → `reservations.row_version` |
| Entity | `@Version` on `ReservationEntity` |
| Evidence | Testcontainers IT rejects stale concurrent save |

## Tests

```bash
cd services/station-service
./mvnw -Dtest=ReservationOptimisticLockIntegrationTests test
```

## Not claimed

- `@Version` on `ChargingStationEntity` / rebuild writers
- Closure of #7 / #64
- Freeze attestation
