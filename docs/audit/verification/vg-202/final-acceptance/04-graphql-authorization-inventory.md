# Current GraphQL authorization inventory

Regenerated from `services/station-service/src/main/resources/graphql/station.graphqls` and
`services/operations-service/src/main/resources/graphql/schema.graphqls` on 2026-12-01.

Signed-token HTTP matrix column: coverage by real RS256 JWT + HTTP `/graphql` + PostgreSQL fixtures
(`StationJwtHttpAcceptanceTests`, `OperationsJwtHttpAcceptanceTests`).

| Service and resolver | Field | Required permission | Denial / scope contract | Signed JWT HTTP |
| --- | --- | --- | --- | --- |
| Station `StationGraphQlController` | `stations` | `STATION_READ` | Org-scoped DB page; foreign org denied | Covered (role matrix) |
| Station `StationGraphQlController` | `station` | `STATION_READ` | Missing/foreign station null in authorized org; foreign org error | Covered |
| Station `StationGraphQlController` | `stationConnectors` | `STATION_READ` | Foreign station empty list | Covered (role matrix) |
| Station `StationTransactionGraphQlController` | `transactions` | `SESSION_READ` | Org-scoped; foreign org denied; technician denied | Covered (role matrix) |
| Station `StationTransactionGraphQlController` | `networkTransactions` | `SESSION_READ`, `INTEGRITY_READ` | Org-scoped list | Covered (role matrix) |
| Station `StationTransactionGraphQlController` | `networkTransactionPage` | `SESSION_READ`, `INTEGRITY_READ` | Org page; foreign station filter denied | Covered |
| Station `StationTransactionGraphQlController` | `stationTransactions` | `SESSION_READ` | Foreign station empty; foreign org error | Covered |
| Station `StationTransactionGraphQlController` | `transaction` | `SESSION_READ` | Scoped lookup | Covered |
| Station `StationTransactionGraphQlController` | `transactionMeterSamples` | `METER_READ` | Cross-tenant denied | Covered |
| Station `StationTransactionGraphQlController` | `transactionCompleteness` | `INTEGRITY_READ` | Cross-tenant denied | Covered |
| Station `StationGraphQlController` | `organizations` | Authenticated subject | Active memberships for subject | Covered (role matrix) |
| Station `StationGraphQlController` | `organization` | `ORG_READ` | Foreign org denied | Covered (role matrix) |
| Station `StationGraphQlController` | `sites` | `SITE_READ` | Org-scoped | Covered |
| Station `StationGraphQlController` | `organizationMembers` | `MEMBER_READ` | Org-scoped | Covered (role matrix) |
| Station `StationGraphQlController` | `administrativeAuditEvents` | `AUDIT_READ` | Org-scoped page; support denied | Covered |
| Station `StationGraphQlController` | `registerStation` | `STATION_REGISTER` | Org/site checks | Covered (role matrix) |
| Station `StationGraphQlController` | `mapStation` | `STATION_REGISTER` (+ `PLATFORM_ADMIN` for cross-tenant) | Quarantine map allowed; cross-tenant blocked | Covered |
| Station `StationGraphQlController` | `createOrganization` | `PLATFORM_ADMIN` | Non-platform denied | Covered (role matrix) |
| Station `StationGraphQlController` | `createSite` | `SITE_MANAGE` | Support denied after downgrade | Covered |
| Station `StationGraphQlController` | `inviteMember` | `MEMBER_MANAGE` | Owner invite | Covered (role matrix) |
| Station `StationGraphQlController` | `updateMemberRole` | `MEMBER_MANAGE` | Final-owner protected; self-escalation denied | Covered |
| Station `StationGraphQlController` | `revokeMember` | `MEMBER_MANAGE` | Next-request denial after revoke | Covered |
| Station `StationGraphQlController` | `provisionStationCredential` | `CREDENTIAL_PROVISION` | Owner allowed | Covered (role matrix) |
| Station `StationGraphQlController` | `rotateStationCredential` | `CREDENTIAL_ROTATE` | Support denied | Covered (role matrix) |
| Station `StationGraphQlController` | `revokeStationCredential` | `CREDENTIAL_REVOKE` | Operator denied; owner allowed | Covered (role matrix) |
| Operations `StationStatusGraphQlController` | `stationStatus` | `STATION_READ` via Station | Foreign station null; membership fail-closed | Covered |
| Operations `StationStatusGraphQlController` | `stationStatuses` | `STATION_READ` via Station | Org-scoped connection | Covered |

## Remaining open for #14

- Live membership revocation/downgrade propagation across Operations replicas (#6 coordination).
- Exhaustive DRIVER/HOST/FLEET future-role default-deny executable matrix (roles not yet productized).
- Owner review / full acceptance closure of #14.
