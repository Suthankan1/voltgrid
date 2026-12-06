# ENG-202-14 — VG-202 external evidence still requiring owner/provider

| Field | Value |
| --- | --- |
| Task | `ENG-202-14` / #591 |
| Parent | #4 (VG-202) |
| Tested SHA | `2f4410d851e6bc1541c289d1e88bd81443a6dc50` (signed) |
| Candidate base | `7809cff0fe9413446d93f0ca8fcad63af152d75c` (`origin/main` after #1194) |
| Classification | VERIFY → list only; no production code change; no fabricated approvals |
| Credit | ADR 0001; parent #4 acceptance reconciliation; [`13-human-and-external-gates.md`](../../../programme/recovery-2026-12-02/13-human-and-external-gates.md); VG-202 identity architecture; ENG-202-01..13 software evidence |

## Acceptance mapping

| Criterion | Disposition |
| --- | --- |
| List provider MFA/recovery, human accessibility and production IdP evidence still requiring an owner/provider | This register |
| Trace parent criteria to source | Parent #4: “Provider MFA/recovery and manual accessibility remain human/provider evidence”; R.3E asks for manual login accessibility and provider MFA/recovery evidence |
| Record tested SHA / commands / CI / limitations | Docs-only VERIFY; SHA on this tip; no new automated suite beyond `validate_tracker.py` + git checks |

## What software already covers (not claimed as external closure)

| Area | Software evidence on main | Still external? |
| --- | --- | --- |
| OIDC BFF login/callback/logout/PKCE/CSRF/redirect | ENG-202-03; oidc-provider tests; VG-202 `03b` | No (local/fixture IdP) |
| JWT iss/aud/exp/JWKS negatives | ENG-202-02 | No |
| Session refresh / logout races / multi-process | ENG-202-04..06; ADR 0018 runtime | Prod topology/restore still #520 |
| Membership role revalidation | ENG-202-07 | No |
| Role×permission matrices | ENG-202-08 | No |
| Tenant propagation | ENG-202-09 | No |
| Device credentials / fingerprint / denied audit / runtime DB logins | ENG-202-10..13 | Auth/Ops runtime LOGIN bootstrap gap noted in ENG-202-13 |
| Automated Operator a11y (`pnpm test:a11y`) | Operator CI / VG-202 `03b` | Does **not** replace human G1–G8 accessibility acceptance |

Local Keycloak/fixtures prove protocol and BFF behavior. They do **not** prove production IdP policy, MFA enrollment/recovery operations, or signed human accessibility acceptance.

## External evidence register (still required)

| ID | Evidence still required | Owner / provider | Why software cannot close it | Related refs | Status |
| --- | --- | --- | --- | --- | --- |
| EXT-VG202-MFA | Production (or approved staging) IdP MFA policy: factors required for operator/admin personas, enrollment proof, bypass/exception policy | Identity owner + IdP provider | MFA lives in the external IdP (ADR 0001); VoltGrid must not implement custom MFA | ADR 0001; #4 R.3E; `docs/security/identity-provider-evaluation.md` | **OPEN / BLOCKED_EXTERNAL** |
| EXT-VG202-RECOVERY | Provider account-recovery / password-reset / authenticator-loss procedures with owner-accepted residual risk | Identity owner + IdP provider | Recovery UX and proofs are IdP-owned; fabricating recovery reports is prohibited | ADR 0001 operational implications; #4 | **OPEN / BLOCKED_EXTERNAL** |
| EXT-VG202-A11Y-HUMAN | Human login/accessibility acceptance beyond automated axe/Playwright a11y (manual keyboard/screen-reader path on real login, signed findings) | Owner + UX/accessibility reviewers + participants | G1–G8 human acceptance; agents must not invent participant outcomes | `13-human-and-external-gates.md` G1–G8; #4 R.3E “manual login accessibility” | **OPEN / BLOCKED_EXTERNAL** |
| EXT-VG202-IDP-PROD | Production IdP selection, issuer DNS/TLS, egress/CIDRs, confidential client secrets distribution, approved network policy | Identity/infra owner | Production login remains blocked until provider endpoints and network policy are verified | Gate “Production IdP egress/CIDRs”; ADR 0001 remaining dependencies (VG-203) | **OPEN / BLOCKED_EXTERNAL** |
| EXT-VG202-BFF-PROD | Production shared BFF PostgreSQL topology, secret distribution, sizing/redundancy, isolated restore drill before traffic | Owner / platform | #520 closed as software contract; production rollout still needs owner approval | BLOCKERS `B-SESSION` / #520; ENG-202-01 gap note | **OPEN / BLOCKED_EXTERNAL** |

## Explicit non-claims

- No MFA enrollment, recovery drill, pen-test, legal review, or human a11y signature is asserted here.
- Green CI / local Keycloak / `pnpm test:a11y` are **not** substitutes for the rows above.
- Closing ENG-202-14 as a list does **not** close parent VG-202 external activation or master #64.
- CommercialActivationGate and broader VG-209 gates remain under `13-human-and-external-gates.md` and ENG-209-*.

## Commands

```sh
# Docs-only VERIFY
python3 docs/development/completion/validate_tracker.py
git diff --check
python3 .github/scripts/validate-branch-name.py cursor/b007-eng-202-external-evidence-fd24
```

## Changes in this delivery

- Evidence register only (`docs/audit/current-head/evidence/ENG-202-14-vg-202-external-evidence.md`)

## Limitations

- Tracker ledger (`TASKS.csv` / CHECKPOINT / EVIDENCE) deferred to exclusive writer.
- Owner must supply actual artifacts for each OPEN row before any production-login readiness claim.
- Independent human review of this register still required.
