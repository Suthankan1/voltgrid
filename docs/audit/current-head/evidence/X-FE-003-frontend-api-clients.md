# X-FE-003 frontend API client inventory

This review covers the fetched data in Operator Web and Driver Web, including BFF authentication calls, GraphQL adapters, delegated collection clients and the browser organization switch. The base is the local checkout of main at `22cfaa140da215a5d766b559501dc9fd1c8f90f0` following [#1123](https://github.com/Suthankan1/voltgrid/pull/1123). Task [#523](https://github.com/Suthankan1/voltgrid/issues/523) credits the existing Operations backend authorization from [#483](https://github.com/Suthankan1/voltgrid/pull/483) and Driver Web session-only headers from [#481](https://github.com/Suthankan1/voltgrid/pull/481).

## Identity, transport and error rules

- Both BFFs use a server-held user access token and verified active organization. Browser cookies carry an opaque session ID. The authentication modules check expiry or refresh, then use the Station organization-access endpoint to confirm current membership. Operator private readers stop before a GraphQL request when the session resolves as anonymous. Driver route callers use session-derived headers, and protected actions compare the active tenant to the requested tenant. Operator complaint intake uses the existing origin and current-session mutation guard and binds the request to that tenant.
- `STATION_GRAPHQL_URL` and `OPERATIONS_GRAPHQL_URL` select destinations. Operator admin operations require an explicitly configured Station destination. The Operator organization list distinguishes unavailable results from an empty list, and admin pages use the verified session organization. This incorporates the existing local organization-picker work from `bfccebfe07f87503c07f5f42478da49e01eb8966` and `a77d5f0fd2a11142a1bf8e221804069848009534`, tracked under [#990](https://github.com/Suthankan1/voltgrid/issues/990). The OIDC client credentials identify the BFF to the identity provider and are used only for the provider protocol. They never authorize a GraphQL operation. The optional Operator wallet owner, refund receipt and offline probe settings supply query selectors. They cannot populate the bearer or tenant header. Station still applies live tenant and role checks to those queries.
- Private GraphQL requests are bounded, use `cache: "no-store"`, and reject redirects. Auth route responses use private, no-store headers. The client adapters do not retry failed requests or writes. Selected Operations collection readers can make a second bounded read on the first page when the backend expressly reports an unavailable cursor field or key. Discovery and waitlist flows can issue separate gate and data operations. Auth refresh is a provider protocol step and does not replay the original GraphQL call.
- Backends resolve the tenant and permission independently. Operations tokens are verified by its JWT filter and current membership is enforced by `OperationsTenantAuthorizationService`; Station applies its JWT filter and `TenantAuthorizationService`. Resource-specific checks include the subject-bound Driver reads and command workflow in the [route ownership matrix](X-FE-002-driver-route-ownership.md). UI error states distinguish unavailable or invalid responses from explicitly absent records where the backend contract supports that distinction.
- Explicitly public BFF pages and redirects remain available. Anonymous auth session probes return an anonymous projection. Discovery and other public Driver shells retain their local display and require a valid session before requesting protected data. Health routes and static assets do not acquire user credentials.

## Driver Web

Sources below are under [`apps/driver-web/src/lib`](../../../../apps/driver-web/src/lib). Except for the auth rows, the destination is Station GraphQL and the request carries the signed-in user's bearer and tenant. The Station resolver column refers to classes under [Station GraphQL](../../../../services/station-service/src/main/java/com/voltgrid/station/api/graphql).

| Source | Resource or operations | Timeout | Authorization and response boundary |
| --- | --- | --- | --- |
| `accessibility-survey-api.ts` | Accessibility survey gates and verified accessible sites | 5 s | Accessibility Survey, tenant `ORG_READ`. Checks gate and each survey's tenant, status and verification flags. Stable unavailable messages |
| `discovery-api.ts` | `discoverSites` | 5 s | Station, tenant `STATION_READ`. Checks viewport and result page, validates site and connector details |
| `driver-command-api.ts` | `driverRequestStartTransaction`, `driverRequestStopTransaction` | 8 s | Station, `DRIVER_COMMAND` plus tenant target and owned session on stop. Checks selected tenant before sending, validates returned command target and idempotency key, maps any unconfirmed response safely |
| `driver-history-api.ts` | `driverChargingHistory` | 5 s | Station Transaction, tenant `SESSION_READ` and immutable driver ownership. Validates page and receipt/transaction rows |
| `driver-shell-status-api.ts` | `driverShellStatus` | 5 s | Driver Shell, tenant `ORG_READ`. Parses gate status |
| `driver-vehicle-api.ts` | `vehicleCatalogueStatus`, `driverVehicles` | 8 s | Driver Vehicle, `DRIVER_COMMAND` and vehicle subject. Checks both gate and row contract |
| `live-session-api.ts` | `driverLiveSession` | 8 s | Station Transaction, `SESSION_READ` and subject link. A missing envelope is unavailable. An explicit null projection is absent. Validates returned station and transaction |
| `localization-api.ts` | `localizationStatus`, `localizationCatalog` | 5 s | Localization, tenant `ORG_READ`. Checks requested locale catalog and gate |
| `micromobility-api.ts` | `micromobilityStatus` | 5 s | Micromobility, tenant `ORG_READ`. Checks capability status |
| `reservation-api.ts` | `reservationGateStatus`, `driverReservations` | 5 s | Reservation, `SESSION_READ`, tenant and subject scope. Validates gate and reservation rows |
| `route-planner-api.ts` | `routePlannerStatus`, `routePlan` | 5 s | Route Planner, `SESSION_READ`, matching tenant and subject for plan. Checks plan ID, scope and gates |
| `session-receipt-api.ts` | `driverSessionReceipt` via `sessionReceipt` alias | 8 s | Session Receipt, `RECEIPT_READ` and driver session ownership. Checks receipt ID, tenant, and billing shape. Malformed envelopes are unavailable |
| `waitlist-api.ts` | `waitlistStatus`, `stationWaitlist` | 5 s | Waitlist, `SESSION_READ`, matching tenant and subject for entry. Validates gate, target and entry fields |
| `auth.ts` | Station `GET /api/operator/organization-access` | 3 s | User bearer, selected organization in query string. Requires active membership and an exact returned organization |
| `oidc.ts` and auth route callers | OIDC discovery, authorization code, refresh and revocation | 5 s provider configuration | Confidential BFF client with PKCE and signed token validation. Endpoint discovery and JWKS follow the configured issuer and OIDC library |

## Operator Web

Sources below are under [`apps/operator-web/src/lib`](../../../../apps/operator-web/src/lib), except the organization selector. Station and Operations use separate configured GraphQL URLs. Unless marked as a mutation, these clients use the revalidated user bearer and tenant header for a read. Station resolver names refer to [Station GraphQL](../../../../services/station-service/src/main/java/com/voltgrid/station/api/graphql).

| Source | Endpoint and capability | Timeout | Authorization and parsing |
| --- | --- | --- | --- |
| `admin-api.ts` | Station organizations, sites, members, credentials, tokens and audit | 6 s | Station and administrative resolvers enforce action-specific membership and permission. Bounded membership pages, origin/session guard on mutations and safe request rejection |
| `commissioning-api.ts` | Station commissioning gate and cases | 5 s | Commissioning resolver and scoped case selection, validates gate and cases |
| `complaint-support-api.ts` | Operations support gate and complaint intake mutation | 5 s read, 8 s intake | `COMPLAINT_SUPPORT`. Mutation uses origin and current membership guard. Parses gate and ticket/reference shape and withholds backend messages |
| `compliance-registry-api.ts` | Station compliance registry | 5 s | Compliance registry resolver, organization-scoped rows, validates status and records |
| `corporate-allowance-api.ts` | Station allowance status and fleet rules | 5 s | Corporate Allowance resolver enforces organization permission. Checks program rule data |
| `fleet-portal-api.ts` | Station fleet portal gates and fleets | 5 s | Fleet Portal resolver and organization-scoped fleets. Checks flags and list shape |
| `fraud-risk-api.ts` | Operations fraud risk queue, delegates to collection loader | 5 s per read | `FRAUD_READ`. Bounded connection, cursor and records. Explicit first-page compatibility only |
| `gateway-api.ts` | Station licensed gateway status | 5 s | Gateway resolver and organization read gate. Parses activation status |
| `geospatial-api.ts` | Station site geospatial data | 5 s | Site/geospatial access for the selected organization, checks ID and coordinate/timezone fields |
| `host-portal-api.ts` | Station host site dashboards | 5 s | Host Portal resolver and assigned site boundary, validates rollups and disabled views |
| `lankaqr-api.ts` | Station LankaQR status | 5 s | LankaQR organization gate, validates readiness flags |
| `load-management-api.ts` | Station load management status and site query | 5 s | Load Management tenant and site authorization, parses limits, allocation and gate |
| `micromobility-api.ts` | Station micromobility status and EVSE capabilities | 5 s | Micromobility tenant and site/EVSE selectors, validates rows and gates |
| `notification-outbox-api.ts` | Operations notification connection and bounded legacy list | 5 s per read | `NOTIFICATION_READ`. Parses cursor and records. Explicit first-page compatibility only |
| `ocpi-api.ts` | Station OCPI readiness | 5 s | OCPI organization access, validates readiness model |
| `offline-id-token-api.ts` | Station offline IdToken local list status | 5 s | Offline local list gate, validates allowed fields and readiness |
| `offline-resilience-api.ts` | Station offline resilience gates and optional disposition probe | 5 s | Offline Resilience resolver authorizes tenant data. Probe status and transaction settings are selectors. Checks response and gates |
| `operational-tickets-api.ts` | Operations ticket triage page and bounded legacy list | 5 s per read | `TICKET_READ`. Checks stage, records and cursor. Explicit first-page compatibility only |
| `operations-api.ts` | Operations station status page and individual projection | 5 s | `STATION_STATUS_READ`. Checks connection, cursor and projected records |
| `operations-collection-page.ts` | Operations shared fraud, maintenance and SLA pagination transport | 5 s per read | Respective domain resolver permission. Checks recognized pagination errors, row bound and cursor |
| `partner-api.ts` | Station partner integration status | 5 s | Partner integration organization gate. Validates enabled and availability fields |
| `plug-and-charge-api.ts` | Station Plug and Charge status | 5 s | Plug and Charge organization gate. Validates readiness and policy |
| `predictive-maintenance-api.ts` | Operations maintenance anomaly queue, delegates to collection loader | 5 s per read | `MAINTENANCE_READ`. Checks connection and domain records. Explicit first-page compatibility only |
| `privacy-retention-api.ts` | Station privacy and retention gates | 5 s | Privacy Retention resolver with organization authorization. Checks capability state |
| `promotion-api.ts` | Station promotion gates and rules | 5 s | Promotion resolver enforces organization access. Validates campaign rows |
| `refund-api.ts` | Station refund status and optional receipt selector | 5 s | Refund resolver enforces organization and receipt permission. Validates gate and records |
| `reimbursement-api.ts` | Station reimbursement gates and fleet claims | 5 s | Reimbursement resolver applies organization and fleet scope. Parses claims, hours and gates |
| `remote-command-capability-api.ts` | Station command capability gate | 5 s | Station organization command capability permission. Checks mode and enablement |
| `roaming-settlement-api.ts` | Station roaming settlement organization summary | 5 s | Roaming Settlement tenant scope. Parses settlement and readiness fields |
| `session-receipt-api.ts` | Station operational receipt | 5 s | `RECEIPT_READ`, tenant-scoped lookup and billing validation |
| `settlement-export-api.ts` | Station settlement export gate | 5 s | Settlement Export tenant permission. Validates gate and file-export posture |
| `sla-analytics-api.ts` | Operations SLA metrics, delegates to collection loader | 5 s per read | `SLA_READ`. Checks connection, cursor and metrics. Explicit first-page compatibility only |
| `smart-charging-api.ts` | Station smart charging status and optional schedules | 5 s | Smart Charging resolver applies tenant and site scope. Validates schedule and gate objects |
| `solar-bess-api.ts` | Station solar/BESS status and selected site snapshot | 5 s | Solar/BESS resolver applies tenant and site scope. Validates telemetry, status and gate fields |
| `station-api.ts` | Station fleet, station, network transaction, meter and integrity reads, remote commands and capability mutations | 5 s per read, 6 s mutation | Station and Transaction resolver permissions and tenant ownership. Mutations use current origin and session. Validates read records and action response, with stable denial copy |
| `station-registration.ts` | Station registration mutation | 5 s | Explicit local write gate, matching origin, current session, Station register permission. Validates input and maps success, duplicate or uncertain outcome |
| `status-freshness-api.ts` | Station connector freshness policy | 5 s | Station connector status tenant gate. Validates names and numeric thresholds |
| `tariff-api.ts` | Station tariff versions | 5 s | Tariff resolver enforces tenant read permission. Checks tariff rows and money fields |
| `v2g-api.ts` | Station V2G readiness and optional site enrollments | 5 s | V2G tenant and site grants. Checks enrollment rows, masks backend text |
| `wallet-api.ts` | Station wallet gates and optional owner selector | 5 s | Wallet and ledger tenant permission. The owner selector is scoped by Station and is not principal identity. Checks wallet and money fields |
| `auth.ts` | Station `GET /api/operator/organization-access` | 3 s | User bearer with membership checked for the selected organization. Validates organization and role |
| `oidc.ts` and auth route callers | OIDC discovery, authorization code, refresh and revocation | 5 s provider configuration | Confidential BFF authentication, PKCE and signed token verification |
| `components/shell/organization-selector.tsx` | Same-origin `POST /api/auth/switch-org` | 6 s | Session cookie and same-origin validation, membership check on requested organization and exact response organization before refreshing UI |

## Verification matrix

| Case | Evidence |
| --- | --- |
| Missing or wrong-tenant session | Driver command fixture and Operator complaint mutation fixture verify zero upstream calls. The earlier Driver fallback suite sets legacy variables and verifies that they cannot provide a session. |
| Expired or revoked session | Existing independent Keycloak/PostgreSQL BFF test exercises logout, expiry, live membership changes and persisted revocation. Operator private GraphQL clients now fail before forwarding when the revalidated session is anonymous. |
| Cross-tenant and foreign resource | Existing signed Station and Operations HTTP cases verify live member permission and resource restrictions. [Driver route proof](X-FE-002-driver-route-ownership.md) includes subject isolation. |
| Invalid request | Complaint input guards, route and cursor input tests, and Driver command tenant checks. |
| Timeout, unavailable and unauthorized response | Driver command fixture exercises aborted request and 401/503, with no retry. Operations and Station transport tests exercise service rejection and malformed data. |
| Malformed or wrong response | Driver command and live-session tests exercise malformed envelope, absent object and wrong target. Operator tests verify no raw backend error in complaint intake. |
| Public behavior and private cache | Driver Chromium navigation exercises anonymous shells and private sign-in transitions. Both API client families set no-store and reject redirects. |

The downstream host enforces its own membership and resource authorization.

The source inspection found 14 direct `fetch` calls in Driver Web and 51 in Operator Web. Each sets redirect rejection, no-store, and an explicit timeout. OIDC library calls are inventoried separately.

The final local suites passed 130 Driver unit cases, 470 Operator unit cases, six Driver Chromium cases, five targeted Operator Chromium cases and six independent BFF runtime cases. The full 53-case Operator Chromium suite passed on the preceding build with the same organization picker changes. TypeScript and the production builds passed in both apps.
