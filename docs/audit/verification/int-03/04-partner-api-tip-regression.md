# INT-03 partner API — tip regression (fixtures only)

Dated 2026-12-02 (Asia/Colombo). Product foundation residual for [#44](https://github.com/Suthankan1/voltgrid/issues/44) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #44). Related surface notes also cite [#61](https://github.com/Suthankan1/voltgrid/issues/61) in dossier 03 — do not reopen.

Tip-refreshes [01-partner-api-readiness.md](01-partner-api-readiness.md), [02-jpa-partner-api-store.md](02-jpa-partner-api-store.md), and [03-partner-api-graphql-surface.md](03-partner-api-graphql-surface.md) on current `main`: Flyway V50 + `JpaPartnerApiStore` remain the durable path, sandbox client/webhook registration stays fingerprint-scoped with `live_*Authorized=false`, GraphQL status/clients/webhooks + sandbox mutations stay `ORG_READ` / `ORG_MANAGE`-gated, and `PartnerApiActivationMode.DISABLED` continues to block live partner traffic and webhook delivery. **Fixtures / sandbox only — no partner claims.** Commercial / OCPI live sync / payment gates remain **DISABLED**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332` (post `#316` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Partner schema | Flyway `V50__partner_api_readiness_foundation.sql` | clients + webhooks + idempotency; live gates false |
| Durable store | `JpaPartnerApiStore` | `JpaPartnerApiStoreIntegrationTests` |
| Service | `PartnerApiReadinessService` — sandbox register; fingerprints only; activation DISABLED | `PartnerApiReadinessServiceTests` |
| GraphQL surface | `partnerApiStatus` / clients / webhooks + sandbox register mutations | `PartnerApiGraphQlController` + schema |
| Operator policy mirror | `partner-api-policy` activation DISABLED; no live delivery | `partner-api-policy.test.mjs` |
| Live / commercial gates | Stay DISABLED — no production OAuth / live webhooks / OCPI / payments | Explicit non-claim |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=PartnerApiReadinessServiceTests,JpaPartnerApiStoreIntegrationTests,PartnerApiGraphQlControllerTests,PartnerApiMigrationTests test

cd ../../apps/operator-web
node --test tests/partner-api-policy.test.mjs

python3 tests/infrastructure/verify-int03-partner-api-contract.py
```

## Coordination

- Avoids Worker A DRV-04 (`#353`) and Worker B PAY-02 (`#354`).
- Avoids open FLT-01/02 (`#351`/`#352`) and peer tip PRs.

## Not claimed

- Closure of [#44](https://github.com/Suthankan1/voltgrid/issues/44), [#61](https://github.com/Suthankan1/voltgrid/issues/61), or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Production partner OAuth or live partner traffic
- Live webhook delivery
- OCPI live sync / payment / `CommercialActivationGate` enablement
