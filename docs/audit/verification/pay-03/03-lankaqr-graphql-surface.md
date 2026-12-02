# PAY-03 — LANKAQR GraphQL surface

- **Refs**: [#49](https://github.com/Suthankan1/voltgrid/issues/49), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #49)
- **Builds on**: [02-jpa-lankaqr-store.md](02-jpa-lankaqr-store.md)

## Change

| Item | Delivery |
|---|---|
| Status gate | `lankaQrStatus` — `captureMode=DISABLED`, `liveCaptureAllowed=false` |
| Reads | `lankaQrIntent`, `lankaQrIntentByOrder` (org-scoped) |
| Mutations | `createSandboxLankaQrIntent`, `expireLankaQrIntent` |
| Auth | `ORG_READ` / `ORG_MANAGE` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=LankaQrGraphQlControllerTests,LankaQrServiceTests test
```

## Not claimed

- Bank/acquirer approval or live LANKAQR capture
- Closure of #49 / #64
