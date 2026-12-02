# 17 — GitHub issue-state snapshot and acceptance mismatch

**Observed:** 2026-12-02, baseline main `d38504df3e05752bfadb2768178c52ad897d833e`.

This document records GitHub issue state separately from feature acceptance. Issue state is an administrative field; it is not proof that code or external acceptance criteria are complete.

## 1. Master issue

| Issue | Title | GitHub state |
|---:|---|---|
| #64 | VoltGrid commercial development — master tracking issue | OPEN |

Issue #64 describes 52 product capabilities and nine engineering milestones. Its own checklist and acceptance criteria must be reconciled with current main.

## 2. Engineering milestone issue state

| Issue | Milestone | GitHub state at snapshot | Required audit treatment |
|---:|---|---|---|
| #3 | VG-201 — Verify merged core hardening | CLOSED | Reproduce regression criteria and reconcile every historical finding |
| #4 | VG-202 — Identity and access management | CLOSED | Do not equate closed with IAM acceptance; inspect unchecked criteria and later reconciliation |
| #5 | VG-203 — Transport encryption/network boundaries | CLOSED | Verify actual WSS/gRPC/Kafka/PostgreSQL TLS and deployed configuration evidence |
| #6 | VG-204 — Distributed reliability/outbox recovery | CLOSED | Verify current multi-instance, retry, DLT, replay and ordering evidence |
| #7 | VG-205 — Bounded data access/database lifecycle | CLOSED | Verify pagination, query bounds, restore, retention and owner/counsel gates |
| #8 | VG-206 — DevSecOps/supply chain | CLOSED | Verify scans, provenance, org settings and release artifact evidence |
| #9 | VG-207 — Observability/SRE/recovery | CLOSED | Verify trace/alert/runbook evidence and actual paging/field SLO gates |
| #10 | VG-208 — OCPP charging operations/metering | CLOSED | Verify full protocol/session/command/meter matrix and distinguish simulator from hardware |
| #11 | VG-209 — Release verification/penetration test/human sign-off | CLOSED | Reconcile carefully: the issue body still lists independent pen test, 5,000-station load/recovery, G1–G8 human tests, participant study and owner approval as required evidence |

### Specific contradiction: #11

Issue #11's body explicitly says it is a tracking issue, not evidence of completion. Its definition of done says to keep it open until actual external acceptance. Its acceptance criteria require actual CI, measured load/recovery, participant results, independent security report and owner approval.

The current GitHub API nevertheless reports #11 CLOSED.

The existing `docs/development/autonomous-execution/human-external-gates.md` and VG-209 attestation dossier also list these gates as OPEN/BLOCKED.

The audit agent must not automatically reopen #11, and must not assume its closure proves release readiness. Preserve the current issue state and track the residual gates through #64 and the VG-209 evidence register unless the owner explicitly directs otherwise.

## 3. Product feature issue state

The current feature catalogue labels these capabilities as foundation landed/implemented with acceptance pending. GitHub issue state is shown separately below.

| Issue | Feature ID | Capability | GitHub state |
|---:|---|---|---|
| #12 | SEC-01 | Operator identity / OIDC | CLOSED |
| #13 | CORE-01 | Multi-tenant organization/site model | CLOSED |
| #14 | SEC-02 | Organization/role/resource authorization | CLOSED |
| #15 | SEC-03 | Charging-station device identity | CLOSED |
| #16 | SEC-04 | Immutable administrative audit trail | CLOSED |
| #17 | ADM-01 | EMSP/CPO compliance registry | OPEN |
| #18 | ADM-02 | Privacy/consent/retention | OPEN |
| #19 | CORE-02 | Geospatial site metadata | OPEN |
| #20 | CORE-03 | EVSE capability model | OPEN |
| #21 | CORE-04 | Status freshness/trust | OPEN |
| #22 | AUTH-01 | RFID/token management | OPEN |
| #23 | OPS-01 | Production remote operations | OPEN |
| #24 | PAY-01 | Versioned tariff engine | CLOSED |
| #25 | PAY-06 | Refunds/disputes/reconciliation | OPEN |
| #26 | PAY-02 | Licensed gateway integration | OPEN |
| #27 | PAY-05 | Receipts/invoices | OPEN |
| #28 | DRV-10 | Sinhala/Tamil/English localization | OPEN |
| #29 | DRV-02 | Map/discovery/filtering | CLOSED |
| #30 | DRV-01 | Driver PWA/mobile experience | OPEN |
| #31 | DRV-04 | Driver remote start/stop | OPEN |
| #32 | DRV-05 | Live charging session | CLOSED |
| #33 | DRV-06 | Driver charging history | CLOSED |
| #34 | OPS-05 | Low-connectivity/offline resilience | OPEN |
| #35 | OPS-02 | Incident/ticket management | OPEN |
| #36 | ADM-03 | Complaint/support portal | OPEN |
| #37 | OPS-03 | Notifications | OPEN |
| #38 | HOST-01 | Site-host portal | OPEN |
| #39 | HOST-02 | Installation/commissioning workflow | OPEN |
| #40 | DRV-03 | Vehicle profile/compatibility | OPEN |
| #41 | FLT-01 | Fleet/depot portal | OPEN |
| #42 | FLT-02 | Corporate allowances | OPEN |
| #43 | FLT-03 | Home/public/depot reimbursement | OPEN |
| #44 | INT-03 | Partner API/webhooks | OPEN |
| #45 | INT-01 | OCPI interoperability | OPEN |
| #46 | INT-02 | Roaming settlement | OPEN |
| #47 | ADM-05 | Settlement/reporting exports | OPEN |
| #48 | ADM-04 | Fraud/risk controls | OPEN |
| #49 | PAY-03 | LANKAQR/ad-hoc QR | OPEN |
| #50 | PAY-04 | Wallet/credits | OPEN |
| #51 | PAY-07 | Promotions/idle/off-peak rates | OPEN |
| #52 | DRV-08 | Reservations | OPEN |
| #53 | OPS-04 | SLA/reliability analytics | OPEN |
| #54 | DRV-11 | Accessibility-aware discovery | OPEN |
| #55 | DRV-07 | Route planner | OPEN |
| #56 | DRV-09 | Waitlist/queue ETA | OPEN |
| #57 | ENR-01 | Static/dynamic load management | OPEN |
| #58 | ENR-02 | Scheduled smart charging | OPEN |
| #59 | MIC-01 | Two-/three-wheeler support | OPEN |
| #60 | OPS-06 | Predictive/anomaly maintenance | OPEN |
| #61 | INT-04 | Plug & Charge readiness | OPEN |
| #62 | ENR-03 | Solar/BESS integration | OPEN |
| #63 | ENR-04 | Demand response/V2G | OPEN |

At this snapshot, 9 product issues are closed and 43 are open. The master issue #64 is also open, giving 44 open issue records in the search result.

## 4. Required acceptance reconciliation

For every closed issue:

1. Read the full original issue body and all comments.
2. Read its linked PRs and verification dossiers.
3. Compare each original acceptance criterion with current main source.
4. Verify the tests exercise the real boundary.
5. Record what remains incomplete or externally blocked.
6. Preserve the current GitHub issue state unless the owner instructs otherwise.

For every open issue:

1. Check whether a foundation has already landed.
2. Identify current missing acceptance criteria.
3. Do not reimplement merged work.
4. Split remaining work into microtasks.
5. Keep the issue open until evidence and owner policy permit closure.

## 5. Required terminology

Use separate statuses for:

- GitHub issue state.
- Implementation status.
- Integration status.
- Test/verification status.
- Owner acceptance.
- External acceptance.
- Production deployment.
- Commercial activation.

Do not use “closed” as a synonym for “complete”.
