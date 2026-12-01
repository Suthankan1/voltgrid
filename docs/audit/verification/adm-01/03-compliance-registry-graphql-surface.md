# ADM-01 — Compliance registry GraphQL surface

- **Refs**: [#17](https://github.com/Suthankan1/voltgrid/issues/17), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #17)
- **Builds on**: [01-compliance-registry-foundation.md](01-compliance-registry-foundation.md)

## Change

| Item | Delivery |
|---|---|
| Status | `complianceRegistryStatus` — counsel `UNVERIFIED_BY_DEFAULT` |
| Reads | `complianceAuthorityRecords`, `complianceAuthorityRecord` |
| Gate | `evaluateCommercialActivation` via `CommercialActivationGate` |
| Claim | No counsel verification; no live commercial go-live |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=ComplianceRegistryGraphQlControllerTests test
```

## Not claimed

- Counsel verification of Sri Lankan instruments; closure of #64
