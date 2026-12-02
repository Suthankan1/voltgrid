# 13 — Human and external gates

## Purpose

These gates cannot be completed by an autonomous coding agent alone. The agent may prepare technical evidence and workflows, but it must not invent signatures, legal opinions, partner agreements, physical test results or human acceptance.

The existing VG-209 and human/external-gate documents remain authoritative and must be refreshed against current main.

| Gate | Responsible party | Required evidence | Software work may continue? |
|---|---|---|---|
| Owner-signed release-freeze attestation | Owner/release engineer | Named release candidate SHA, date, attestor and signed approval | Yes |
| Branch protection and repository rulesets | Repository owner/admin | Required checks, reviews, force-push/delete restrictions and verified settings | Yes; no merge until policy exists |
| PDPA/data-retention/purge policy | Qualified counsel + owner | Current legal review, retention schedule, lawful basis, legal holds and approved purge policy | Yes; keep destructive purge disabled |
| Independent penetration test | Independent security provider | Scope, report, findings and remediation/accepted-risk record | Yes; no production claim |
| Representative 5,000-station load/recovery | SRE/engineering owner | Approved workload model, measured load, failure injection and recovery report | Yes; do not claim capacity before test |
| G1–G8 human acceptance | Owner, UX/accessibility reviewers and participants | Actual task outcomes, usability/accessibility findings and signed acceptance | Yes |
| Production IdP egress/CIDRs | Identity/infra owner | Verified provider endpoints and approved network policy | Yes; production login remains blocked |
| ACM/WSS production cutover | Infra/security owner | Domain/certificate, TLS and external reachability evidence | Yes |
| Managed Kafka/MSK or approved broker | Infra owner | Service activation, security, cost and recovery approval | Yes; local Kafka remains valid for local tests |
| Production paging rota | SRE owner | Named on-call ownership, coverage and escalation path | Yes; production SLO claims blocked |
| Licensed payment provider | Finance/counsel/owner | Provider license, contract, sandbox approval, production approval and settlement terms | Yes; real capture disabled |
| LANKAQR/bank/acquirer | Finance/partner owner | Provider integration agreement and certification | Yes; QR capture disabled |
| OCPI/roaming partner | Partner owner | Signed agreement, credential exchange and conformance evidence | Yes; live sync/settlement disabled |
| Physical charger/OEM validation | Hardware/field owner | Model/firmware, OCPP security profile, physical start/stop/meter tests | Yes; hardware activation disabled |
| ISO 15118/Plug & Charge PKI | OEM/PKI partner | Trust chain, provisioning, revocation and compatible vehicle/EVSE evidence | Yes; activation disabled |
| Utility/electrical approval | Electrical partner/utility | Approved import/export limits, safe fallback and V2G/demand response approval | Yes; live dispatch disabled |
| Map/geocoder licensing | Product/legal owner | Redistribution/license terms and production key | Yes; map provider remains disabled where required |
| Trilingual safety/complaint copy | Native reviewers/counsel | Sinhala/Tamil/English human review and approved content | Yes; do not claim reviewed translations |
| CommercialActivationGate | Owner | Approved compliance, commissioning and partner evidence | Yes; remain unwired/disabled |
| Public SLA/uptime claims | Product/counsel | Valid denominator, sufficient observations and approved claims | Yes; public claims disabled |

## External-gate handling rules

1. Identify the owner and evidence artifact.
2. Keep the gate in `OPEN` or `BLOCKED_EXTERNAL` until evidence exists.
3. Continue independent software work.
4. Keep related activation flags fail-closed.
5. Do not use CI green as a substitute for approval.
6. Do not fabricate a test report, contract, legal review, participant feedback or signature.
7. Record the exact release candidate SHA that was reviewed.
8. Re-run affected verification when software changes after external testing.

## Existing VG-209 freeze document

The repository contains `docs/audit/verification/vg-209/02-owner-signed-freeze-attestation.md`. It explicitly reserves signature fields for a human and says no signature is fabricated. Preserve that rule.

The master issue #64 must remain open until its applicable software and external acceptance criteria are met. Do not reopen or close VG-209 issue #11 solely because a new planning document exists.
