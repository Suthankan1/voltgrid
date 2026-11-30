# Autonomous slice — restricted runtime DB login

- **Base main**: `36afabc2a4129c57e2c89bafb0e62b0d82d69621`
- **Issue**: #16 (SEC-04)
- **Branch**: `remediation/vg-202-runtime-db-login`

## Post-merge verification (Task 1)

- PRs #110–#117 final-head checks: Build/Test and security SUCCESS where applicable; tip `36afabc` security/CodeQL SUCCESS (docs-only push; Station content validated on #116 merge).
- Local Station regression (key classes): 90 tests, 0 failures — V25 migrate, denied audit, JWT matrices, DB-side station paging, command claim/dispatch/timeout, generation fencing, outbox quarantine.

## This slice

V26 minimum privileges + Flyway/app identity split + `RestrictedRuntimeLoginIntegrationTests` using actual LOGIN (not `SET ROLE`).

## Next

Continue #14 inventory regeneration and remaining signed JWT gaps; then #7 transaction/list pagination families.
