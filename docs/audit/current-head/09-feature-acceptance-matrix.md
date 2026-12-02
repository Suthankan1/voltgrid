# 09 — Feature acceptance matrix (52 capabilities)

**Audited SHA:** `e1fbe99c9da9a0f6aa38d3e9e7ecfffcd883271e`

GitHub issue state is administrative only.

| ID | Issue | Capability | Phase | GitHub | Catalogue | Audit classification | Notes |
|---|---:|---|---|---|---|---|---|
| SEC-01 | #12 | Operator identity / OIDC | A | CLOSED | Foundation landed / Implemented | **Functional but unverified** | VG-202 evidence exists; owner/IdP MFA gates open |
| SEC-02 | #14 | Org/role/resource authorization | A | CLOSED | Foundation landed / Implemented | **Functional but unverified** | Role claim extracted; Operations GraphQL lacks operation-specific permission checks (F-SEC-001) |
| SEC-03 | #15 | Charging-station device identity | A | CLOSED | Foundation landed / Implemented | **Functional but unverified** | Credential row versions present; hardware profile external |
| SEC-04 | #16 | Immutable admin audit trail | A | CLOSED | Foundation landed / Implemented | **Functional but unverified** | Denied-audit path present; retention counsel gate open |
| CORE-01 | #13 | Multi-tenant org/site model | A | CLOSED | Foundation landed / Implemented | **Functional but unverified** | Tenant propagation present; historical ownership mapping residual |
| ADM-01 | #17 | EMSP/CPO compliance registry | A | OPEN | Foundation landed | **Partially integrated** | UI/foundation present; legal compliance external |
| ADM-02 | #18 | Privacy/consent/retention | A | OPEN | Foundation landed | **Partially integrated** | Dry-run retention; PDPA counsel gate |
| CORE-02 | #19 | Geospatial site metadata | B | OPEN | Foundation landed | **Partially integrated** | Map provider licensing external |
| CORE-03 | #20 | EVSE capability model | B | OPEN | Foundation landed | **Partially integrated** | Hardware verification external |
| CORE-04 | #21 | Status freshness/trust | B | OPEN | Foundation landed | **Partially integrated** | Operator UI recently merged; freshness policy verify |
| AUTH-01 | #22 | RFID/token management | B | OPEN | Foundation landed | **Partially integrated** | VG-208 token fingerprint work; offline policy verify |
| OPS-01 | #23 | Production remote operations | B | OPEN | Foundation landed | **Partially integrated** | Capability gates; LIVE hardware disabled |
| PAY-01 | #24 | Versioned tariff engine | C | CLOSED | Foundation landed | **Partially integrated** | UI merged #459 before final CI; acceptance pending |
| PAY-06 | #25 | Refunds/disputes/reconciliation | C | OPEN | Foundation landed | **Partially integrated** | Ledger/reconciliation foundation |
| PAY-02 | #26 | Licensed gateway integration | C | OPEN | Foundation landed | **Foundation only** | Live provider DISABLED |
| PAY-05 | #27 | Receipts/invoices | C | OPEN | Foundation landed | **Partially integrated** | Immutable receipt foundation |
| DRV-10 | #28 | Sinhala/Tamil/English localization | C | OPEN | Foundation landed | **Partially integrated** | Native review external |
| DRV-02 | #29 | Map/discovery/filtering | C | CLOSED | Foundation landed | **Partially integrated** | Map licensing external |
| DRV-01 | #30 | Driver PWA/mobile experience | C | OPEN | Foundation landed | **Partially integrated** | OIDC #421 merged; env auth fallback residual (F-SEC-002) |
| DRV-04 | #31 | Driver remote start/stop | C | OPEN | Foundation landed | **Partially integrated** | Simulator path; LIVE disabled; closed #470/#400 superseded/partial |
| DRV-05 | #32 | Live charging session | C | CLOSED | Foundation landed | **Partially integrated** | Payment display DISABLED |
| DRV-06 | #33 | Driver charging history | C | CLOSED | Foundation landed | **Partially integrated** | Ownership/isolation verify remaining |
| OPS-05 | #34 | Offline resilience | C | OPEN | Foundation landed | **Foundation only** | Charger offline mode DISABLED |
| OPS-02 | #35 | Incident/ticket management | D | OPEN | Foundation landed | **Partially integrated** | AtomicLong reference sequence (F-DATA-001); NoOp notify (F-FEAT-001) |
| ADM-03 | #36 | Complaint/support portal | D | OPEN | Foundation landed | **Partially integrated** | NoOp messaging port runtime @Component |
| OPS-03 | #37 | Notifications | D | OPEN | Foundation landed | **Foundation only** | LocalCapture adapter; paid providers absent |
| HOST-01 | #38 | Site-host portal | D | OPEN | Foundation landed | **Partially integrated** | Fail-closed UI foundations |
| HOST-02 | #39 | Commissioning workflow | D | OPEN | Foundation landed | **Foundation only** | CommercialActivationGate unwired |
| DRV-03 | #40 | Vehicle profile/compatibility | D | OPEN | Foundation landed | **Partially integrated** | #419 merged vehicle list; #420 closed with alternate file names superseded |
| FLT-01 | #41 | Fleet/depot portal | D | OPEN | Foundation landed | **Partially integrated** |  |
| FLT-02 | #42 | Corporate allowances | D | OPEN | Foundation landed | **Foundation only** | Settlement DISABLED |
| FLT-03 | #43 | Reimbursement | D | OPEN | Foundation landed | **Foundation only** | Payout DISABLED; #436 largely superseded |
| INT-03 | #44 | Partner API/webhooks | D | OPEN | Foundation landed | **Foundation only** | Live traffic DISABLED |
| INT-01 | #45 | OCPI interoperability | D | OPEN | Foundation landed | **Foundation only** | Live sync DISABLED |
| INT-02 | #46 | Roaming settlement | D | OPEN | Foundation landed | **Foundation only** | Settlement DISABLED |
| ADM-05 | #47 | Settlement/reporting exports | D | OPEN | Foundation landed | **Foundation only** | Roaming export DISABLED |
| ADM-04 | #48 | Fraud/risk controls | D | OPEN | Foundation landed | **Foundation only** | Adverse actions DISABLED |
| PAY-03 | #49 | LANKAQR/ad-hoc QR | D | OPEN | Foundation landed | **Foundation only** | Capture DISABLED |
| PAY-04 | #50 | Wallet/credits | D | OPEN | Foundation landed | **Foundation only** | Live money DISABLED |
| PAY-07 | #51 | Promotions/idle/off-peak | D | OPEN | Foundation landed | **Foundation only** | Live apply DISABLED |
| DRV-08 | #52 | Reservations | D | OPEN | Foundation landed | **Foundation only** | Charger-confirmed DISABLED; #426 ahead=0 superseded |
| OPS-04 | #53 | SLA/reliability analytics | E | OPEN | Foundation landed | **Foundation only** | Public uptime DISABLED |
| DRV-11 | #54 | Accessibility-aware discovery | E | OPEN | Foundation landed | **Foundation only** | Inference DISABLED |
| DRV-07 | #55 | Route planner | E | OPEN | Foundation landed | **Foundation only** | Provider DISABLED |
| DRV-09 | #56 | Waitlist/queue ETA | E | OPEN | Foundation landed | **Foundation only** | Guaranteed start DISABLED |
| ENR-01 | #57 | Load management | E | OPEN | Foundation landed | **Foundation only** | Dynamic control DISABLED |
| ENR-02 | #58 | Scheduled smart charging | E | OPEN | Foundation landed | **Foundation only** | Dispatch DISABLED |
| MIC-01 | #59 | Two-/three-wheeler support | E | OPEN | Foundation landed | **Partially integrated** | Battery swap DISABLED; UI #462 |
| OPS-06 | #60 | Predictive maintenance | F | OPEN | Foundation landed | **Foundation only** | AutomatedShutdown DISABLED/SHADOW |
| INT-04 | #61 | Plug & Charge readiness | F | OPEN | Foundation landed | **Foundation only** | Activation DISABLED |
| ENR-03 | #62 | Solar/BESS integration | F | OPEN | Foundation landed | **Foundation only** | Dispatch DISABLED; UI #460 |
| ENR-04 | #63 | Demand response/V2G | F | OPEN | Foundation landed | **Foundation only** | Activation DISABLED |

### Classification counts

- Foundation only: 25
- Partially integrated: 22
- Functional but unverified: 5

None classified as Owner accepted, Production deployed, or Commercially activated.
