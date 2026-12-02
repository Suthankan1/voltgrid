# ADM-03 complaint GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#36](https://github.com/Suthankan1/voltgrid/issues/36) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. GraphQL `complaintSupportStatus` — partner/messaging DISABLED; SLA `DISABLED` + `UNVERIFIED_BY_COUNSEL`; timers off.
2. GraphQL `intakeComplaint` — CUSTOMER_COMPLAINT ticket intake with metadata-only attachments.
3. No paid SMS/email/push enqueue; no counsel-approved deadline invention.

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=ComplaintGraphQlControllerTests,ComplaintIntakeServiceTests,ComplaintSlaPolicyServiceTests test
# BUILD SUCCESS
```

## Not claimed

- Trilingual driver UI / agent queue / guest intake
- Counsel-approved SLA calendar or live messaging
- Closure of #36 / #64
- Partner/OCPI/payment enablement

Tip regression: [03-complaint-support-tip-regression.md](03-complaint-support-tip-regression.md).
