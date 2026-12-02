# PAY-02 — Licensed gateway GraphQL surface

- **Refs**: [#26](https://github.com/Suthankan1/voltgrid/issues/26), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #26)
- **Builds on**: [02-jpa-persistence.md](02-jpa-persistence.md)

## Change

| Item | Delivery |
|---|---|
| Status gate | `licensedGatewayStatus` — `liveMode=DISABLED`, `liveCaptureAllowed=false`, `panCvvAccepted=false` |
| Reads | `licensedGatewayIntent`, `licensedGatewayIntentByKey` (org-scoped) |
| Mutations | `createSandboxLicensedGatewayIntent`, `markLicensedGatewayIntentPending`, `applyLicensedGatewaySandboxCallback` |
| Auth | `ORG_READ` / `ORG_MANAGE` |
| Live capture | Remains `GatewayLiveMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=LicensedGatewayGraphQlControllerTests,LicensedGatewayServiceTests test
```

## Not claimed

- Licensed provider approval or live capture enablement
- PCI PAN/CVV acceptance
- Closure of #26 / #64

Tip regression: [04-licensed-gateway-tip-regression.md](04-licensed-gateway-tip-regression.md).
