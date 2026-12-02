# VG-205 — Authorization token selective optimistic lock

Dated 2026-12-02 (Asia/Colombo). Refs [#7](https://github.com/Suthankan1/voltgrid/issues/7) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #7). AUTH-01 [#22](https://github.com/Suthankan1/voltgrid/issues/22) Refs only.

Selective DATA-004 follow-up: `AuthorizationTokenEntity` is mutated in place by `AuthorizationTokenLifecycleService` (assign/revoke), so JPA `@Version` is safe. Stations remain excluded (detached rebuild writers).

## Change

| Item | Delivery |
|---|---|
| Flyway | `V5__authorization_token_row_version.sql` → `authorization_tokens.row_version` |
| Entity | `@Version` on `AuthorizationTokenEntity` |
| Evidence | Testcontainers IT rejects stale concurrent save |

## Tests

```bash
cd services/authorization-service
./mvnw -Dtest=AuthorizationTokenOptimisticLockIntegrationTests test
```

## Not claimed

- `@Version` on `ChargingStationEntity` / transaction (rebuild writers); connector open `#408`; credential `20-…`
- Closure of #7 / #22 / #64
- Freeze attestation
