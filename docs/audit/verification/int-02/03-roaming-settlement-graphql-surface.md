# INT-02 — Roaming settlement GraphQL surface

- **Refs**: [#46](https://github.com/Suthankan1/voltgrid/issues/46), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #46)
- **Builds on**: [02-jpa-roaming-store.md](02-jpa-roaming-store.md)

## Change

| Item | Delivery |
|---|---|
| Status query | `roamingSettlementStatus` — settlement/export DISABLED |
| Reads | `roamingCdrReconcileRecords`, `roamingCdrReconcileRecord` |
| Mutation | `reconcileSandboxRoamingCdr` |
| Gate | Live partner settlement/export stays DISABLED |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=RoamingSettlementGraphQlControllerTests test
```

## Not claimed

- Live partner settlement/export; closure of #64
