# AUD-NEW-009 — Operations notification adapter gating

**Finding** F-FEAT-001

**Base** `d4dcd1060f05f7c3322e4ba9adec8bcd9c6043ef`

Default Operations deployments omit the local capture adapter and the no-op ticket and complaint adapters. Enable `notification-sandbox` only for local capture. The `prod` and `production` profiles exclude those components even if `notification-sandbox` is also active.

Consented requests with delivery disabled persist as `SKIPPED_DISABLED` with zero attempts. The operator outbox explains the skip, and ticket triage states that automatic notifications are disabled. Requests without consent continue to record `SKIPPED_OPT_OUT`. An explicitly enabled sandbox records successful captures as `SENT_LOCAL`. Paid providers remain disabled.

Apply Flyway V14 before enabling the updated dispatcher. Replace old Operations readers before allowing new outbox writes so they never encounter the new status with the old enum. V14 also prompted pinning the ticket sequence upgrade test to its own V12-to-V13 boundary.

Local verification passed all 170 Operations Service tests with `mvn -o -f services/operations-service/pom.xml test`. Operator Web passed all 449 tests with `pnpm test`, along with TypeScript validation, lint on the changed components, and `pnpm build`.
