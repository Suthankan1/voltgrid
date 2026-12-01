# VG-202 — Operations dual-context membership revoke

- **Refs**: [#14](https://github.com/Suthankan1/voltgrid/issues/14), [#16](https://github.com/Suthankan1/voltgrid/issues/16), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen)
- **Closes residual from**: [13-operations-denied-audit-inventory.md](13-operations-denied-audit-inventory.md) “Ops dual-process membership revoke”

## Evidence

`DualContextOperationsMembershipRevocationIntegrationTests` boots two independent Operations Spring contexts sharing PostgreSQL and a shared Station organization-access fixture (JWKS + membership HTTP).

| Cell | Assertion | Status |
| --- | --- | --- |
| Allow then revoke | Same unexpired bearer authorized on A and B, then denied on B and A after Station fixture returns 403 — no Ops restart | Covered |
| Denied-audit forward | Foreign `organizationId` GraphQL denial from instance B still posts Station denied-audit | Covered |

```bash
cd services/operations-service
./mvnw -Dtest=DualContextOperationsMembershipRevocationIntegrationTests test
# Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
```

## Not claimed

- Closure of #14 / #16 / #64
- BFF shared session store (separate VG-202 slice)
- Retention / legal-hold of audit events (#18)
