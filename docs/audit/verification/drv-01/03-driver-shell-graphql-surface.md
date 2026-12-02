# DRV-01 — Driver shell GraphQL surface

- **Refs**: [#30](https://github.com/Suthankan1/voltgrid/issues/30), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #30)
- **Builds on**: [01-driver-pwa-shell-foundation.md](01-driver-pwa-shell-foundation.md)

## Change

| Item | Delivery |
|---|---|
| Status | `driverShellStatus` — live start/stop, payment, map tiles DISABLED |
| Claim | Shell routes documented; no live journey activation |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=DriverShellGraphQlControllerTests test
```

## Not claimed

- Full driver UI/OIDC; live commands/payments; closure of #64
