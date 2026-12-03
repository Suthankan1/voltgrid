# Driver complaint intake and status

The supported Driver workflow in [#526](https://github.com/Suthankan1/voltgrid/issues/526) includes submitting a complaint from support and retrieving its status by reference. This slice also supplies the Driver intake component of [#896](https://github.com/Suthankan1/voltgrid/issues/896). [Parent #30](https://github.com/Suthankan1/voltgrid/issues/30) and the broader [complaints parent #36](https://github.com/Suthankan1/voltgrid/issues/36) remain open.

## Source and boundaries

- Driver Web serves the support form from `apps/driver-web/src/app/support`. The server actions in `apps/driver-web/src/lib/driver-complaint-actions.ts` call the configured Operations endpoint with the active signed session.
- `DriverComplaintGraphQlController` derives the tenant and owner from authenticated membership, uses the existing complaint intake service and returns the reference and status. The same-tenant and owner filters also apply to subsequent lookups. The submission identifier is scoped to the tenant and subject so retries return the same ticket without sharing references across drivers.
- Operations writes the existing customer complaint ticket and places it in the existing staff queue. Driver accepts English, Sinhala or Tamil complaint content and stores the selected language. Existing messaging, upload and SLA gates continue to apply.

## Evidence

The workflow builds on [PR #1127](https://github.com/Suthankan1/voltgrid/pull/1127) for signed discovery, the LKR quote, receipts, responsive and failure states and [PR #1128](https://github.com/Suthankan1/voltgrid/pull/1128) for a complete owned simulator session. [Shared-session expiry and revocation evidence](https://github.com/Suthankan1/voltgrid/issues/524#issuecomment-7370285756) covers the actual session store.

| Command | Local coverage |
| --- | --- |
| `VOLTGRID_DRIVER_JOURNEY=1 bash integration-tests/oidc/run-membership-lifecycle.sh` | Six authenticated browser cases and the existing membership lifecycle. Mobile starts from the history support link, submits by keyboard, receives the actual reference, verifies staff queue visibility, reloads to check status, and exercises network recovery. Separate tenants and same-tenant peers receive no complaint status. |
| In `services/operations-service`, `./mvnw -B -Dtest=DriverComplaintGraphQlControllerTests,ComplaintGraphQlControllerTests,ComplaintIntakeServiceTests,JpaOperationalTicketStoreIntegrationTests test` | 13 passing tests. Covers signed tenant and actor, invalid and anonymous requests, replay isolation, lookup and existing ticket persistence. |
| Driver build, type check, lint, unit tests and anonymous Chromium | Existing Driver and responsiveness regression coverage. |

## Deployment and remaining product scope

Set Driver's server-side `OPERATIONS_GRAPHQL_URL` to Operations GraphQL. With the endpoint unset, the support page shows the intake unavailable state. No schema migration is required. Rollback can preserve already-created Operations tickets.

The supported Driver navigation covers existing reservation, waitlist and local route records. Authoring those records from Driver remains tracked under [#1003](https://github.com/Suthankan1/voltgrid/issues/1003), [#1043](https://github.com/Suthankan1/voltgrid/issues/1043) and [#1035](https://github.com/Suthankan1/voltgrid/issues/1035). Full interface translation, attachments, messaging, SLA and escalation remain in #896. PWA installation and the wider #30 acceptance remain in the [original trace](C-DRV01-01-driver-pwa-acceptance-trace.md). Physical charger dispatch and payment capture stay disabled.
