# VG-205 — Station credential selective optimistic lock

Dated 2026-12-02 (Asia/Colombo). Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen [#7](https://github.com/Suthankan1/voltgrid/issues/7)). Complements VG-202 credential revoke live-WS evidence (`#416`).

Selective DATA-004 follow-up: `StationCredentialEntity` is mutated in place by `StationCredentialService` (rotate/revoke), so JPA `@Version` is safe. Stations remain excluded (detached rebuild writers). Numbered **20** because open `#408` uses `19-…` for connectors and tip `18-…` covers authorization tokens.

## Change

| Item | Delivery |
|---|---|
| Flyway | `V61__station_credential_row_version.sql` → `station_credentials.row_version` |
| Entity | `@Version` on `StationCredentialEntity` |
| Evidence | Testcontainers IT rejects stale concurrent save |

## Tests

```bash
cd services/station-service
./mvnw -Dtest=StationCredentialOptimisticLockIntegrationTests test
```

## Not claimed

- `@Version` on `ChargingStationEntity` / transaction rebuild writers
- Closure of #7 / #4 / #64
- Freeze attestation
