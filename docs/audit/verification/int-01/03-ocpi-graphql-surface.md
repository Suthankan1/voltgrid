# INT-01 — OCPI GraphQL surface

- **Refs**: [#45](https://github.com/Suthankan1/voltgrid/issues/45), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #45)
- **Builds on**: [02-jpa-ocpi-store.md](02-jpa-ocpi-store.md)

## Change

| Item | Delivery |
|---|---|
| Status gate | `ocpiStatus` — activation DISABLED; target 2.3 / compat 2.2.1 |
| Reads | `ocpiCredentialHandshakes`, `ocpiCredentialHandshake` (org-scoped) |
| Mutation | `negotiateSandboxOcpiCredentials` — fingerprint-only sandbox negotiation |
| Auth | `ORG_READ` / `ORG_MANAGE` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=OcpiGraphQlControllerTests,OcpiReadinessServiceTests test
```

## Not claimed

- Live OCPI module sync / partner data exchange
- Closure of #45 / #64
