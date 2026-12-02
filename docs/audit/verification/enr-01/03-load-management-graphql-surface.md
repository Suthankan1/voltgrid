# ENR-01 — Load management GraphQL surface

- **Refs**: [#57](https://github.com/Suthankan1/voltgrid/issues/57), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #57)
- **Builds on**: [02-jpa-load-management-store.md](02-jpa-load-management-store.md)

## Change

| Item | Delivery |
|---|---|
| Status query | `loadManagementStatus` — `dynamicControlMode=DISABLED` |
| Reads | `siteImportLimit`, `siteStaticLoadAllocations`, `siteRemainingImportAmps` |
| Mutations | `publishSiteImportLimit`, `allocateStaticLoad` |
| Gate | Dynamic remote SetChargingProfile stays DISABLED |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=LoadManagementGraphQlControllerTests test
```

## Not claimed

- Live dynamic profile dispatch; closure of #64
