# Authenticated Driver browser journey

Task [C-DRV01-06](https://github.com/Suthankan1/voltgrid/issues/526) follows the [original Driver PWA acceptance trace](C-DRV01-01-driver-pwa-acceptance-trace.md). [Parent #30](https://github.com/Suthankan1/voltgrid/issues/30) remains open.

## Fixture boundaries

`VOLTGRID_DRIVER_JOURNEY=1 bash integration-tests/oidc/run-membership-lifecycle.sh` runs the production Driver Next.js build against isolated Keycloak, Station, Authorization, Operations, and their actual PostgreSQL databases. The browser exchanges authorization codes with Keycloak and lets the Driver app manage its session. A separate signed fixture call creates the vehicle, tariff quote used for receipt issuance, receipt, reservation, waitlist entry and local route plan. PostgreSQL seeds owned transactions and meter observations so the test can verify real projections before automatic ownership creation ships. Device commands use a credentialed OCPP 2.0.1 socket on loopback. The named Compose override enables SIMULATOR mode for that stack.

The real Station GraphQL guard rejected the normal discovery query because it looked for a top-level page size. It now counts the size in `DiscoverSitesInput`, with the existing page bounds and workload ceiling. The simulator start path now lets the durable Station command service allocate the positive numeric OCPP identifier. Flyway V67 grants the restricted Station runtime only the DML the allocator needs to read and advance its counter. Driver adds compatibility details for the default owned vehicle and calculates LKR estimates against the selected tenant EVSE and its current tariff.

## Local verification

| Command | Result |
| --- | --- |
| `VOLTGRID_DRIVER_JOURNEY=1 bash integration-tests/oidc/run-membership-lifecycle.sh` | Six authenticated Driver cases passed, followed by the existing cross-service membership lifecycle. |
| In `apps/driver-web`, `pnpm test`, `pnpm typecheck`, `pnpm lint`, `pnpm build`, and `pnpm test:e2e` | 130 unit and six anonymous Chromium cases passed. Lint reported one existing unused-parameter warning. |
| In `services/station-service`, `./mvnw -B -Dtest=DriverRemoteCommandServiceTests,StationGraphQlWorkloadIntegrationTests,RestrictedRuntimeLoginIntegrationTests test` | 21 tests passed with zero failures or skips, including the runtime grant and the GraphQL budget. |
| `python3 integration-tests/oidc/test-membership-build-retry.py` | Five retry and failure-propagation cases passed. |

The authenticated cases cover desktop sign-in, discovery, accessible quote loading and errors, owned history, download, fresh and stale observations, mobile read paths, network failure and recovery, cross-driver and cross-tenant denial, and authenticated simulator command exchange. The release candidate runs the same fixture. The PR records the tested revision and hosted verification.

## Remaining acceptance

| Capability | Remaining work |
| --- | --- |
| Charging lifecycle | The command socket acknowledges sandbox commands. The fixture seeds immutable ownership and transaction rows. Authorization-time ownership creation and a single continuous start-to-history lifecycle remain under [#847](https://github.com/Suthankan1/voltgrid/issues/847). |
| Reservations, waitlists and route planning | Driver displays records the test seeded through authorized Station mutations. Driver actions remain under [#1003](https://github.com/Suthankan1/voltgrid/issues/1003) for reservations, [#1043](https://github.com/Suthankan1/voltgrid/issues/1043) for waitlists, and [#1035](https://github.com/Suthankan1/voltgrid/issues/1035) for local route creation. Licensed routing, guaranteed availability and payment capture are gated. |
| Support and complaints | Driver offers support guidance and a link from history. Complaint submission and ticket follow-up need Driver UI under [#896](https://github.com/Suthankan1/voltgrid/issues/896). |
| Charger detail and installation | Discovery shows the connector inline. Dedicated charger detail, QR and install/offline gaps are linked in the [original acceptance trace](C-DRV01-01-driver-pwa-acceptance-trace.md). |
| Shared session expiry | The release fixture from [#524](https://github.com/Suthankan1/voltgrid/issues/524#issuecomment-7370285756) supplies actual expiry and revocation evidence for both applications. |

Payment capture and physical charger dispatch remain disabled. Review or revert the PR as one change. Flyway V67 applies a table grant and preserves existing counters. Rolling back application code leaves the grant in place and requires no data rollback. No production configuration changes are required.
