# Autonomous slice — VG-204 membership revocation + fault matrix

- Date: 2026-12-01 (Asia/Colombo)
- Branch: `cursor/vg-204-multi-instance-membership-revocation`
- Base: main `3977400`
- Refs: #6 only (do not reopen)

## Delivered

- `DualContextMembershipRevocationIntegrationTests` (2 tests)
- `OutboxInfrastructureOutageRecoveryIntegrationTests` (Kafka pause/recover)
- Dossiers `06-…` and `07-…`

## Evidence

```text
DualContextMembershipRevocationIntegrationTests: Tests run: 2, Failures: 0
OutboxInfrastructureOutageRecoveryIntegrationTests: Tests run: 1, Failures: 0
```

## Residual / not claimed

- Live PostgreSQL `docker pause` during Hikari use is not a stable in-process fixture.
- DLT-unavailable and dedicated cross-tenant replay ITs remain open.
- Shared BFF session store remains design-blocked.
