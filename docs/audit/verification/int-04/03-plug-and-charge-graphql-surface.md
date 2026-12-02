# INT-04 — Plug & Charge GraphQL surface

- **Refs**: [#61](https://github.com/Suthankan1/voltgrid/issues/61), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #61)
- **Builds on**: [02-jpa-plug-and-charge-store.md](02-jpa-plug-and-charge-store.md)
- **Pattern**: AUTH-01 station GraphQL → `AuthorizationClient` → authorization-service gRPC

## Change

| Item | Delivery |
|---|---|
| Status query | `plugAndChargeStatus` — `activationMode=DISABLED` |
| Reads | `plugAndChargeCertificates`, `plugAndChargeCertificate` |
| Mutations | `registerSandboxPlugAndChargeCertificate`, `rotateSandboxPlugAndChargeCertificate` |
| Gate | `activatePlugAndChargeProduction` fails closed with `PLUG_AND_CHARGE_ACTIVATION_DISABLED` |
| Contract | authorization.proto INT-04 RPCs; fingerprints only (never raw PEMs) |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=PlugAndChargeGraphQlControllerTests test

cd services/authorization-service
./mvnw -Dtest=GrpcAuthorizationServiceTests,AuthorizationServiceApplicationTests test
```

## Not claimed

- ISO 15118 production activation; OEM/PKI partner go-live; closure of #64
