# VG-204 multi-instance membership revocation

On 2026-12-01 (Asia/Colombo), membership revocation and role downgrade propagation across independent Station Service Spring contexts was verified on `cursor/vg-204-multi-instance-membership-revocation` from main `3977400` (after PRs #123/#124).

Two contexts share disposable PostgreSQL and a fixture JWKS issuer. Membership is loaded from the database on each authorization decision (no in-process membership cache), so a revoke or downgrade committed on instance A is visible on instance B without restart.

| Criterion | Evidence | Status |
| --- | --- | --- |
| Revoke on A denies same unexpired bearer on B | GraphQL `station` and `/api/operator/organization-access` return denial/403 on B after `revokeMember` on A | PASSED |
| Owner retains access on both contexts after revoke | Owner GraphQL and organization-access succeed on B | PASSED |
| Downgrade on A immediately limits writes on B | `ORG_ADMIN` → `SUPPORT` on A; `createSite` denied on B; station read still allowed | PASSED |

Command:

```bash
cd services/station-service
./mvnw -Dtest=DualContextMembershipRevocationIntegrationTests test
```

Result: `Tests run: 2, Failures: 0, Errors: 0, Skipped: 0`.

Shared multi-replica operator BFF sessions remain a separate design item (in-process session store). Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6).

Tip regression after residual wave: [15-multi-instance-membership-revoke-tip-regression.md](15-multi-instance-membership-revoke-tip-regression.md).
