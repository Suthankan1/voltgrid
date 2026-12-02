# ADM-03 — complaint/support tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#36](https://github.com/Suthankan1/voltgrid/issues/36) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #36).

Original cells [01-…](01-complaint-support-foundation.md) and [02-…](02-complaint-graphql-surface.md). Re-verifies complaint intake facade over OPS-02 tickets, metadata-only attachments, and **gates DISABLED** (messaging / partner / SLA timers; SLA verification `UNVERIFIED_BY_COUNSEL`). No counsel-invented deadlines or paid messaging.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332f9bd59be5ce7e8dc4f86c1ff125ac493` (`#341`+`#343`+`#357` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| SLA DISABLED + counsel unverified | `ComplaintSlaPolicyService` | Unit + GraphQL tests |
| Messaging DISABLED | `ComplaintMessagingMode.DISABLED` + `NoOpComplaintMessagingPort` | Intake + status views |
| Partner integration DISABLED | `PartnerIntegrationMode.DISABLED` | Status view |
| GraphQL status/intake fail-closed | `complaintSupportStatus` / `intakeComplaint` | `ComplaintGraphQlControllerTests` |
| Driver policy mirror | `support-complaint-policy.ts` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-adm-03-complaint-support-contract.py

cd services/operations-service
./mvnw -Dtest=ComplaintIntakeServiceTests,ComplaintAttachmentPolicyTests,ComplaintSlaPolicyServiceTests,ComplaintGraphQlControllerTests test

cd apps/driver-web
node --test tests/support-complaint-policy.test.mjs
```

## Coordination

- Avoids open PRs `#308`, `#316`, `#319`, `#321`–`#322`, `#324`, `#327`, `#334`–`#335`, `#337`–`#348`.
- Avoids Worker A INT-01 / frontend (`#344`) / OPS-02 (`#347`) and Worker C AUTH-01 (`#342`) / DRV-10 (`#346`) / FLT-01.

## Explicit non-claims

- Trilingual driver UI / agent queue / secure guest intake
- Counsel-approved SLA calendar or live messaging
- Closure of #36 / #64
- Partner/OCPI/payment enablement
