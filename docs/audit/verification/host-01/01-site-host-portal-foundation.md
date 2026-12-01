# HOST-01 site-host portal foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#38](https://github.com/Suthankan1/voltgrid/issues/38).

## Scope

1. Flyway `V34__site_host_assignment_foundation.sql` — explicit site-host assignments (ACTIVE/REVOKED).
2. `SITE_HOST` role — operational read-only permissions; no ledger/refund/command.
3. `SiteHostAssignmentService` + `HostPortalQueryService` — assigned sites only; missing/stale observations never invent uptime.
4. `HostFinanceViewMode.DISABLED` — revenue/settlement views gated off.
5. Operator-web `host-portal-policy` mirrors finance/uptime gates and assignment filtering.

Partner APIs, OCPI, payments, and `CommercialActivationGate` remain disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=HostPortalQueryServiceTests,SiteHostAssignmentMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/host-portal-policy.test.mjs
# pass
```

## Not claimed

- Full host UI shell / finance-enabled release
- Reconciled revenue or invented uptime percentages
- Closure of #38
