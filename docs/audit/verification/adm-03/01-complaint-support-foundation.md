# ADM-03 complaint/support foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#36](https://github.com/Suthankan1/voltgrid/issues/36).

## Scope

1. `ComplaintIntakeService` — facade over OPS-02 `OperationalTicketIntakeService` (CUSTOMER_COMPLAINT); unique ticket reference reused.
2. `ComplaintSlaPolicyService` — `DISABLED` / `UNVERIFIED_BY_COUNSEL`; no hard-coded deadlines.
3. `ComplaintAttachmentPolicy` — metadata validation only (no blob store).
4. Messaging mode DISABLED; `PartnerIntegrationMode.DISABLED`.
5. Driver-web `support-complaint-policy` mirrors gates.

Partner APIs, OCPI, payments, and `CommercialActivationGate` remain disabled. Native translation review remains external.

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=ComplaintIntakeServiceTests,ComplaintAttachmentPolicyTests,ComplaintSlaPolicyServiceTests test
# BUILD SUCCESS

cd apps/driver-web
node --test tests/support-complaint-policy.test.mjs
# pass
```

## Not claimed

- Trilingual driver UI / agent queue / secure guest intake
- Counsel-approved SLA calendar
- Closure of #36
