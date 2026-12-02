# 11 — Dependency graph and execution order

## 1. Governing rule

This sequence is a starting dependency model derived from issue #64, the feature catalogue, delivery roadmap, ADRs and known verification dossiers. The local audit agent must refine it after inspecting actual source and test dependencies.

Do not run tasks in arbitrary feature-list order. Do not implement a downstream UI while the backend contract, identity, ownership or safety invariant is unresolved.

## 2. Programme stages

### Stage 0 — Repository recovery and audit (mandatory, no product code)

1. Verify exact main SHA and clean checkout.
2. Inventory all tracked files and directories.
3. Reconcile all branches, PRs, commits and force-push evidence.
4. Reconcile current CI and merge timelines.
5. Read existing ADRs, feature catalogue, audit dossiers and all issue acceptance criteria.
6. Review backend, frontend, infrastructure, tests and migrations.
7. Reproduce or disprove risk-register leads.
8. Complete all 52 feature acceptance maps.
9. Refine all microtasks and dependencies.
10. Submit one audit-only PR and wait for owner approval.

### Stage 1 — Delivery governance and correctness foundation

- Configure branch protection/rulesets (owner administration; agent prepares plan only).
- Fix CI merge-before-check and main-cancellation behavior.
- Fix confirmed Operator Web viewport/navigation regression.
- Improve dependency download resilience.
- Reconcile stale execution documents.
- Verify VG-201 historical correctness fixes.
- Add reproducible full release-candidate verification.

These tasks reduce the chance of repeating the same concurrent-agent failures.

### Stage 2 — Security, identity, tenancy and data integrity

Primary dependencies:

`VG-202 → SEC-01/02/03/04 + CORE-01 → VG-203`

Coordinate:

- OIDC identity before private user journeys.
- Tenant/resource ownership before tenant-specific feature data.
- Fine-grained authorization before sensitive mutations.
- Device identity before live station commands.
- Audit trail before privileged financial/operational actions.
- Privacy/retention policy before broad personal data collection.
- Transport security before public or partner-facing activation.

VG-204 and VG-205 are foundational and must be verified before production activation. VG-206 and VG-207 run in the same engineering foundation sequence.

### Stage 3 — Charging truth and remote operations

Primary dependencies:

`CORE-01 → CORE-02/03/04 → AUTH-01 → VG-208 → OPS-01`

Then:

`OPS-01 + SEC-01/02/03 + driver identity → DRV-04`

Verify that station, EVSE and connector are distinct entities. Establish capability, freshness and ownership. A command being accepted is not evidence that charging started. Use observed transaction/session state.

### Stage 4 — Driver and billing pilot

Primary dependency group:

`DRV-01/02/10 + PAY-01 + PAY-02 + PAY-06 + PAY-05 + DRV-04/05/06 + OPS-05`

Required end-to-end journey:

1. Driver authentication.
2. Discover compatible charger.
3. Inspect verified site/EVSE capability and freshness.
4. Obtain a reproducible tariff quote.
5. Start through a capability-gated command.
6. Observe actual session and meter state.
7. Stop and reconcile.
8. Process payment through an approved sandbox/provider.
9. Issue immutable receipt.
10. View driver-owned history.
11. Recover from connectivity/provider interruption.
12. Reach support/complaint intake in reviewed languages.

Minimum complaint intake and trilingual safety/complaint journeys must precede a commercial pilot. Do not enable live payment or physical charging without separate approval.

### Stage 5 — Commercial expansion

Feature groups include:

- DRV-03 vehicle compatibility.
- DRV-08 reservations.
- PAY-03 QR, PAY-04 wallet and PAY-07 promotions.
- OPS-02 tickets and OPS-03 notifications.
- HOST-01/02 host and commissioning.
- FLT-01/02/03 fleet, allowances and reimbursement.
- INT-03 partner API, INT-01 OCPI and INT-02 settlement.
- ADM-03 complaints, ADM-04 fraud/risk and ADM-05 exports.

Important ordering:

- OPS-02 and ADM-03 before support-dependent pilot expansion.
- PAY-06 ledger/reconciliation before wallet, QR, reimbursement or roaming settlement.
- INT-03 credential scopes and partner boundaries before live OCPI.
- INT-01 conformance before INT-02 roaming settlement.
- FLT-01 before FLT-02 allowances and FLT-03 reimbursement.
- HOST-02 commissioning evidence before commercial activation.
- ADM-02 retention/privacy before large-scale PII and evidence attachments.

### Stage 6 — Differentiation and advanced energy

Phase E:

- DRV-07 route planning depends on DRV-02/03, CORE-04, tariff and licensed routing.
- DRV-09 queue ETA depends on sufficient session/utilization history and queue policy.
- DRV-11 accessibility depends on verified site survey attributes.
- OPS-04 analytics depends on defined telemetry/SLIs and OPS-02.
- ENR-01 load management depends on verified meter, EVSE capability, OCPP profiles and electrical limits.
- ENR-02 smart charging depends on ENR-01, fleet/departure constraints and tariff.
- MIC-01 depends on verified two-/three-wheeler hardware and market evidence.

Phase F:

- OPS-06 predictive maintenance depends on labelled faults and measured baseline.
- INT-04 Plug & Charge depends on ISO 15118, PKI, OEM and compatible hardware.
- ENR-03 Solar/BESS depends on ENR-01/02, inverter and storage partners.
- ENR-04 V2G depends on ENR-01/02/03, INT-04 and utility/OEM approval.

These features must remain in shadow/simulator mode until the relevant independent safety, partner and hardware gates pass.

### Stage 7 — Release acceptance

VG-209 is the final release verification gate, not a substitute for completing the features.

It requires one exact release candidate SHA, full CI, security review, migration/restore evidence, performance/recovery tests, human acceptance and external approvals.

## 3. Product capability index

| Phase | Issue | Capability | Primary dependencies |
|---|---:|---|---|
| A | #12 | SEC-01 Operator identity/OIDC | VG-202 |
| A | #14 | SEC-02 Organization/role/resource authorization | SEC-01, CORE-01 |
| A | #15 | SEC-03 Station device identity | SEC-01, VG-203 |
| A | #16 | SEC-04 Administrative audit | SEC-01/02, ADM-02 |
| A | #13 | CORE-01 Multi-tenant organization/site | SEC-01/02 |
| A | #17 | ADM-01 Compliance registry | CORE-01, SEC-02, counsel |
| A | #18 | ADM-02 Privacy/consent/retention | SEC-01/02/04, VG-205, counsel |
| B | #19 | CORE-02 Geospatial site metadata | CORE-01, survey, map license |
| B | #20 | CORE-03 EVSE capability | CORE-01, OCPP/hardware |
| B | #21 | CORE-04 Status freshness/trust | VG-204/207, CORE-03 |
| B | #22 | AUTH-01 RFID/token management | SEC-01/02/03, Authorization Service |
| B | #23 | OPS-01 Production remote operations | VG-208, SEC-02/03/04 |
| C | #30 | DRV-01 Driver PWA/mobile | identity, discovery, charging, payment |
| C | #29 | DRV-02 Map/discovery/filtering | CORE-02/03/04, PAY-01 |
| C | #31 | DRV-04 Driver start/stop | OPS-01, SEC, driver identity |
| C | #32 | DRV-05 Live session | DRV-04, metering, CORE-04 |
| C | #33 | DRV-06 Driver history | identity, PAY-05, ADM-02 |
| C | #28 | DRV-10 Localization | DRV-01, native review |
| C | #24 | PAY-01 Tariff engine | CORE-03, metering, legal |
| C | #26 | PAY-02 Licensed gateway | PAY-01/06, provider |
| C | #27 | PAY-05 Receipts/invoices | PAY-01/02/06, tax/legal |
| C | #25 | PAY-06 Refunds/disputes/reconciliation | ledger, provider callbacks, finance |
| C | #34 | OPS-05 Offline resilience | AUTH-01, VG-204, PAY-06, hardware |
| D | #40 | DRV-03 Vehicle compatibility | CORE-03, DRV-01/02 |
| D | #52 | DRV-08 Reservations | CORE-03, OPS-01, PAY, notifications |
| D | #49 | PAY-03 LANKAQR/QR | PAY-02/06, bank/acquirer |
| D | #50 | PAY-04 Wallet/credits | PAY-02/06, legal/accounting |
| D | #51 | PAY-07 Promotions/idle/off-peak | PAY-01/05/06 |
| D | #35 | OPS-02 Incident/ticket management | events, support |
| D | #37 | OPS-03 Notifications | ADM-02, consent, provider |
| D | #38 | HOST-01 Site-host portal | CORE-01, SEC-02, PAY, OPS-02 |
| D | #39 | HOST-02 Commissioning | CORE-02/03, compliance, electrical partner |
| D | #41 | FLT-01 Fleet/depot portal | CORE-01, SEC-02, DRV-03 |
| D | #42 | FLT-02 Corporate allowances | FLT-01, AUTH-01, PAY |
| D | #43 | FLT-03 Reimbursement | FLT-01/02, PAY-06 |
| D | #44 | INT-03 Partner API/webhooks | SEC-01/02/04, VG-203/205 |
| D | #45 | INT-01 OCPI | CORE, PAY, INT-03, partner |
| D | #46 | INT-02 Roaming settlement | INT-01, PAY-06, ADM-05 |
| D | #36 | ADM-03 Complaint/support | OPS-02, DRV-10, ADM-02 |
| D | #48 | ADM-04 Fraud/risk | SEC, PAY, AUTH-01, telemetry |
| D | #47 | ADM-05 Settlement/reporting exports | PAY-06, HOST-01, INT-02 |
| E | #55 | DRV-07 Route planner | DRV-02/03, CORE-04, licensed routing |
| E | #56 | DRV-09 Waitlist/queue ETA | OPS-03/04, session history |
| E | #54 | DRV-11 Accessibility-aware discovery | CORE-02, DRV-02, site surveys |
| E | #53 | OPS-04 SLA/reliability analytics | CORE-04, OPS-02, VG-207 |
| E | #57 | ENR-01 Load management | CORE-03, OPS-01, meter, electrical limits |
| E | #58 | ENR-02 Smart charging | ENR-01, FLT-01, PAY-01 |
| E | #59 | MIC-01 Two-/three-wheeler support | CORE-03, DRV-03, hardware |
| F | #60 | OPS-06 Predictive maintenance | OPS-04, labelled faults |
| F | #61 | INT-04 Plug & Charge | SEC-03, VG-203, ISO 15118, PKI/OEM |
| F | #62 | ENR-03 Solar/BESS | ENR-01/02, HOST-02, inverter/storage |
| F | #63 | ENR-04 Demand response/V2G | ENR, INT-04, utility/OEM |

## 4. Single-agent execution rule

Execute one task at a time in dependency order. The task list is not permission to launch multiple agents. If a task exposes an architectural dependency, pause that task, record the dependency and update the graph before proceeding.

## 5. Safe skip rule

If a task is already satisfied:

1. Inspect the current implementation.
2. Run the required test on current main.
3. Verify the test actually exercises the relevant production path.
4. Record the exact source, command, result, SHA and CI link.
5. Mark `ALREADY_VERIFIED`.
6. Do not change code just to create a commit.
