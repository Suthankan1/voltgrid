# ADM-03 — complaint intake UI

Dated 2026-12-02 (Asia/Colombo). Product UI residual for [#36](https://github.com/Suthankan1/voltgrid/issues/36) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires operator Help → `intakeComplaint` over the landed Operations GraphQL surface. Displays durable ticket `referenceCode` / `ticketId`. Partner integration, paid messaging, and counsel-approved SLA timers stay **DISABLED**; counsel verification remains **UNVERIFIED_BY_COUNSEL**. No invented legal deadlines, phone numbers, or support emails.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `fa7612d3` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Status query | `getComplaintSupportStatus` | Node API test |
| Intake mutation | `intakeComplaint` → reference | Node API test |
| Policy mirrors | SLA/messaging/partner DISABLED | Policy test |
| Help UI | `/help` complaint form | Help component test |
| Attachments | metadata-only omitted in UI submit | API sends `attachments: []` |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/complaint-support-policy.test.mjs tests/complaint-support-api.test.mjs tests/help-components.test.mjs

python3 tests/infrastructure/verify-adm03-complaint-intake-ui-contract.py
```

## Not claimed

- Full #36 closure / trilingual native review
- Paid messaging provider delivery
- Counsel-approved SLA calendars or public deadlines
- Partner/OCPI escalation channels
