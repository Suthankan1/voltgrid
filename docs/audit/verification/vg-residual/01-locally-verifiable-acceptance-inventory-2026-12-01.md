# VG-202–208 locally verifiable acceptance inventory

Dated 2026-12-01 (Asia/Colombo). Residual consolidation for Refs [#4](https://github.com/Suthankan1/voltgrid/issues/4)–[#10](https://github.com/Suthankan1/voltgrid/issues/10).

This document does **not** close those issues, waive human/security gates, or authorize live hardware, partner, OCPI, payments, or `CommercialActivationGate`.

Main tip at authoring: after INT-02 `#182` (`7a180a9`).

## Purpose

Inventory existing local evidence under `docs/audit/verification/vg-202` … `vg-208` and record what remains locally verifiable versus what still needs human, partner, or environment-gated acceptance.

## Evidence map (present dossiers)

| Milestone | Issue | Primary evidence dirs | Locally strong today | Still open / not claimed here |
| --- | --- | --- | --- | --- |
| VG-202 | #4 | `vg-202/`, `vg-202/final-acceptance/` | JWT/HTTP matrices, BFF OIDC provider tests, denied-audit service APIs, tenant GraphQL denials | Full browser session lifecycle, membership revocation while live, historical ownership mapping, production DB role separation |
| VG-203 | #5 | `vg-203/` | PostgreSQL TLS lifecycle, Kafka TLS wire + cert expiry/rotation cells, proxy trust notes | Full WSS/gRPC/proxy deployment acceptance, effective cloud settings |
| VG-204 | #6 | `vg-204/` | Outbox ack/recovery, multi-instance relay ownership, membership revocation fencing, fault-injection matrix docs | Broader poison/DLT outage campaigns under approved load |
| VG-205 | #7 | `vg-205/` | List/meter bounds, GraphQL workload limits, restore notes | Application replay after restore at release freeze, wider retention coordination |
| VG-206 | #8 | `vg-206/` | CI SCA/IaC/SBOM jobs, advisory remediation notes | Finding-by-finding Critical/High disposition with reachability and owner exceptions |
| VG-207 | #9 | `vg-207/` | ServiceDown fire/clear evidence notes | End-to-end traces, redaction under load, measured SLIs/SLOs, notification delivery |
| VG-208 | #10 | `vg-208/` | Durable dispatch, timeout/reconnect matrices, WebSocket simulator cells | Approved physical hardware, full RFID privacy matrix on hardware, production activation |

## Local commands (regression smoke for residual acceptance)

Run on a developer machine with Docker available for Testcontainers. These re-check known local gates; they are not VG-209 release evidence.

```bash
# Station (representative residual gates)
cd services/station-service
./mvnw -Dtest=DeniedAdministrativeAuditIntegrationTests,OrganizationAccessDeniedAuditTests,AdministrativeAuditServiceTests,RestrictedRuntimeLoginIntegrationTests,KafkaTlsCertificateLifecycleIntegrationTests,V2gServiceTests,LankaQrServiceTests,RoamingSettlementMigrationTests test

# Authorization
cd services/authorization-service
./mvnw -Dtest=PlugAndChargeReadinessServiceTests,PlugAndChargeMigrationTests,AuthorizationServiceApplicationTests test

# Operations
cd services/operations-service
./mvnw -Dtest=PredictiveMaintenanceServiceTests,PredictiveMaintenanceMigrationTests test

# Operator policy gates (DISABLED modes)
cd apps/operator-web
node --test tests/ocpi-policy.test.mjs tests/partner-api-policy.test.mjs tests/wallet-policy.test.mjs tests/lankaqr-policy.test.mjs tests/roaming-settlement-policy.test.mjs tests/promotion-policy.test.mjs tests/plug-and-charge-policy.test.mjs tests/v2g-policy.test.mjs tests/solar-bess-policy.test.mjs tests/predictive-maintenance-policy.test.mjs
```

Record pass/fail with exact commit SHA before citing in any release discussion.

## Honest residual (do not auto-close)

1. Independent penetration test and human G-series gates remain under [#11](https://github.com/Suthankan1/voltgrid/issues/11) / VG-209.
2. Physical charger and licensed payment provider acceptance remain external.
3. Catalogue “foundation landed” language means technical scaffolding with DISABLED activation — not commercial completion.

## Not claimed

- Closure of #4–#10 or #64
- Commercial production readiness
- Enablement of any live activation mode
