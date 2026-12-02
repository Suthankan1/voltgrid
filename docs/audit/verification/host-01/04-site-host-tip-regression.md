# HOST-01 — site-host portal tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#38](https://github.com/Suthankan1/voltgrid/issues/38) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #38).

Original cells [01-…](01-site-host-portal-foundation.md), [02-…](02-jpa-site-host-assignment-store.md), [03-…](03-host-portal-graphql-surface.md). Re-verifies assignment-scoped host reads, JPA store, GraphQL portal surface, and **gates DISABLED** (`HostFinanceViewMode.DISABLED`; `uptimeClaimAllowed=false`). No invented uptime or revenue.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332f0e719984e667ea324129d08c5351a73` (`#316` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Assignment foundation | Flyway `V34__site_host_assignment_foundation.sql` | Migration tests |
| Durable store | `JpaSiteHostAssignmentStore` | Integration tests |
| Finance gate DISABLED | `HostPortalQueryService.FINANCE_VIEW_MODE` | Query + GraphQL tests |
| Uptime claim false | `HostPortalStatusView` / site snapshot | GraphQL asserts |
| Fail-closed finance query | `HOST_FINANCE_DISABLED` | GraphQL exception handler |
| Operator policy mirror | `host-portal-policy.ts` | Static + node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-host-01-site-host-contract.py

cd services/station-service
./mvnw -Dtest=HostPortalQueryServiceTests,HostPortalGraphQlControllerTests,JpaSiteHostAssignmentStoreIntegrationTests,SiteHostAssignmentMigrationTests test

cd apps/operator-web
node --test tests/host-portal-policy.test.mjs
```

## Coordination

- Avoids open PRs `#308`, `#316`, `#319`, `#321`–`#322`, `#324`, `#327`, `#334`–`#335`, `#337`–`#346`.
- Avoids Worker A OPS-02 / frontend (`#344`) and Worker C AUTH-01 (`#342`) / DRV-10 (`#346`).

## Explicit non-claims

- Finance-enabled host release / reconciled revenue
- Invented uptime percentages
- Closure of #38 / #64
- Live CommercialActivationGate / payment / partner enablement
