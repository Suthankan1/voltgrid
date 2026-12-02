# OPS-01 — Remote command capability GraphQL surface

- **Refs**: [#23](https://github.com/Suthankan1/voltgrid/issues/23), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #23)
- **Builds on**: [01-capability-gated-remote-commands.md](01-capability-gated-remote-commands.md)

## Change

| Item | Delivery |
|---|---|
| Status | `remoteCommandCapabilityStatus` — unlock/reset/firmware DISABLED |
| Evaluate | `evaluateRemoteStartCapability` — allow-list check without dispatch |
| Existing | `requestStartTransaction` / `requestStopTransaction` remain capability-gated |
| Gate | `CommercialActivationGate` stays unwired |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=RemoteCommandCapabilityGraphQlControllerTests test
```

## Not claimed

- Unlock/reset/ChangeAvailability/firmware; live hardware; closure of #64
