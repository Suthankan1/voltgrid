# HOST-02 commissioning foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#39](https://github.com/Suthankan1/voltgrid/issues/39).

## Scope

1. Flyway `V35__commissioning_case_foundation.sql` — versioned commissioning cases + immutable evidence refs.
2. `CommissioningCaseService` — draft/submit/approve/reject; required evidence; technician≠reviewer.
3. `CommissioningActivationGate` — denies missing/incomplete/rejected/expired; allows only non-expired APPROVED.
4. Prior rejected versions remain immutable; revision opens a new version.

`CommercialActivationGate`, partner/OCPI/payments remain unwired/disabled. No physical installation or regulatory approval claimed.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=CommissioningCaseServiceTests,CommissioningCaseMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS
```

## Not claimed

- Electrical partner checklist validation / physical commissioning
- Blob storage for evidence binaries
- Closure of #39
