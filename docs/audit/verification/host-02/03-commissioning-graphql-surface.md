# HOST-02 commissioning GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#39](https://github.com/Suthankan1/voltgrid/issues/39) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Queries `commissioningActivation` and `commissioningCaseHistory`.
2. Mutations open/attach/submit/approve/reject with technician≠reviewer enforcement.
3. `commercialActivationWired` always false — CommercialActivationGate stays unwired.
4. Authorization via `SITE_READ` / `SITE_MANAGE`; no physical installation claim.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=CommissioningCaseServiceTests,CommissioningGraphQlControllerTests test
# BUILD SUCCESS
```

## Not claimed

- Electrical partner checklist validation / physical commissioning
- Blob storage for evidence binaries
- Closure of #39 / #64
- Partner/OCPI/payment enablement
