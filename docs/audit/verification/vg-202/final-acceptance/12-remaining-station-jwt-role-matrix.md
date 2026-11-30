# VG-202 / SEC-02 — Remaining Station signed JWT role matrix

- **Issue**: [#14](https://github.com/Suthankan1/voltgrid/issues/14)
- **Branch**: `remediation/vg-202-remaining-jwt-matrix`
- **Preserves**: #113 mapStation matrix, #115 transaction/meter/completeness matrices

## Capability

Extends `StationJwtHttpAcceptanceTests` with
`signedTokensEnforceRoleBoundariesOnRemainingStationFields` covering previously uncovered
Station GraphQL fields under real RS256 JWTs, two organizations, and role-specific memberships
(owner, operator, support, finance, technician).

## Tests

| Assertion area | Result |
| --- | --- |
| `stations` paging scoped; foreign org denied | Pass |
| `stationConnectors` aliases | Pass |
| `organizations` / `organization` / `organizationMembers` | Pass |
| `transactions` / `networkTransactions` for finance; technician session denial | Pass |
| Support denied `administrativeAuditEvents` and `createSite` | Pass |
| `registerStation`, `inviteMember` | Pass |
| Credential provision / rotate / revoke permission boundaries | Pass |
| `createOrganization` denied without platform admin | Pass |

Inventory regenerated in `04-graphql-authorization-inventory.md`.

## Not claimed

- Closure of #14 (replica revocation/#6, owner review).
- DRIVER/HOST/FLEET product roles.
