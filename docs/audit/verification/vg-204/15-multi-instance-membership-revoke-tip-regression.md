# VG-204 multi-instance membership revoke — tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #6; #6 is closed).

Original cell [#125](https://github.com/Suthankan1/voltgrid/pull/125) / [06-…](06-multi-instance-membership-revocation.md). Re-verifies that two independent Station Spring contexts sharing PostgreSQL deny the same unexpired bearer after revoke/downgrade on a peer (no in-process membership cache). Adds a static Mac gate so DB-backed authorization cannot silently regress to a cacheable path.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `37397b5b2f8367f2df2cafb2d704a677ac0fb700` (`#332` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Revoke on A denies bearer on B | Shared PostgreSQL membership row + dual Spring contexts | `revokeOnInstanceADeniesSameTokenOnInstanceB` |
| Downgrade on A limits writes on B | Same DB read path on each authorize | `downgradeOnInstanceAIsVisibleOnInstanceBWithoutRestart` |
| No membership cache | `TenantAuthorizationService.authorizedRole` calls `findByOrganizationIdAndUserId` each decision | Static gate forbids `@Cacheable` on auth/membership path |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=DualContextMembershipRevocationIntegrationTests test

python3 tests/infrastructure/verify-vg204-membership-revoke-contract.py
```

## Coordination

- Avoids `#308` OPS-01 UI, `#314`–`#316` / `#319` / `#321`–`#322` / `#324` / `#326`–`#328`.
- Avoids Worker A `#329` SBOM gate-failure lane and Worker C IaC / runbook lanes.

## Not claimed

- Shared multi-replica operator BFF session store
- Closure of #6 / #64
- Broader poison/DLT load campaigns
