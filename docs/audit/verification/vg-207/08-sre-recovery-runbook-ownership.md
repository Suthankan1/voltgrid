# VG-207 SRE recovery runbook ownership inventory (refresh)

Dated 2026-12-02 (Asia/Colombo). Residual observability acceptance for [#9](https://github.com/Suthankan1/voltgrid/issues/9) (Refs only; do not reopen). Programme tracking Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

Tip-refreshes the Mac-documentable **recovery runbook ownership** map after alert route ownership ([05-…](05-alert-notification-route-ownership.md)), local Alertmanager null receiver ([06-…](06-local-alertmanager-null-receiver.md)), and SLI candidates ([07-…](07-sli-candidate-inventory.md)) landed. Complements paging inventory with the **operator/SRE action** side: who owns which checked-in recovery procedure when an alert fires.

Does **not** claim production on-call rota success, paid paging delivery, measured SLOs, or closure of #9.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `869ff66f` (`#323` on `main`; includes `#305`/`#309`/`#310`/`#320`) |

## Recovery runbook catalogue (in-repo)

| Runbook | Location | Trigger / alert hook | Intended owner (inventory) | Mac posture |
| --- | --- | --- | --- | --- |
| ServiceDown fire → clear drill | [03-service-down-alert-recovery.md](03-service-down-alert-recovery.md) | `ServiceDown` | Platform on-call (unset) | Automated drill **FIXED**; production page **OPEN** |
| Alert / notification route ownership | [05-…](05-alert-notification-route-ownership.md) | All local alerts → `local-null` | Observability / platform | Catalogue + static gate **FIXED** |
| Local Alertmanager null receiver | [06-…](06-local-alertmanager-null-receiver.md) | Prometheus → `:9093` | Observability / platform | Loopback null receiver **FIXED**; egress paging **OPEN** |
| Quarantined outbox inspect & replay | [vg-204/02-…](../vg-204/02-distributed-reliability-ordering-and-fencing.md) § Operational Runbook; GraphQL `requeueQuarantinedOutboxEvent` | `StationQuarantinedEventsDetected` | Station / ops replay owner | Control-plane + IT evidence on main; live rota **OPEN** |
| Certificate & secret lifecycle / rotation | [vg-203/02-…](../vg-203/02-transport-encryption-and-network-boundaries.md) § Certificate and Secret Lifecycle Runbook; [ADR 0011](../../../adr/0011-transport-encryption-and-network-boundaries.md) §5 | Cert expiry / TLS reject matrices (`05`–`07`) | Platform / security | Local lifecycle ITs **FIXED**; ACM/MSK human cutover **OPEN** (`vg-203/08-…`) |
| Local multi-service demo | [docs/local-demo.md](../../../../local-demo.md) | Dev bring-up | Developers | Documented; not a production recovery path |
| Processor / data-subject rights runbooks | [compliance/external-counsel-gates.md](../../../compliance/external-counsel-gates.md) | Counsel gates | Counsel + owner | **OPEN** — not claimed here |

“Intended owner” remains an **inventory placeholder** until a human names a rota. Listing a runbook does not create a page or authorize paid messaging.

## Alert → runbook wiring (local)

| Alert (`alerts.yml`) | Severity | Primary recovery runbook |
| --- | --- | --- |
| `ServiceDown` | critical | ServiceDown drill (`03-…`) |
| `StationRelayLagHigh` | warning | Outbox/relay ops (VG-204 reliability dossier family) |
| `StationQuarantinedEventsDetected` | critical | Quarantine inspect & replay (`vg-204/02-…`) |
| `OcppHandshakeFailureRateHigh` | warning | Station / OCPP transport (VG-203 / VG-208 matrices; no separate SRE page) |
| `OperationsProjectionLagHigh` | warning | Operations projection maintainers (metrics in `07-…`) |

## Automated Mac evidence

```bash
python3 tests/infrastructure/verify-sre-recovery-runbook-ownership.py
```

The script asserts:

1. Sibling VG-207 dossiers `03`/`05`/`06`/`07` and this inventory exist.
2. Quarantine runbook heading and GraphQL `requeueQuarantinedOutboxEvent` remain in-tree.
3. Certificate lifecycle runbook headings remain in `vg-203/02-…` and ADR 0011.
4. `alerts.yml` still defines the five named alerts; paid messaging stays `DISABLED`.
5. Local Alertmanager compose still binds `127.0.0.1:9093` with `local-null`.

## Disposition

| Item | Disposition | Owner |
| --- | --- | --- |
| In-repo SRE recovery runbook ownership inventory + static gate (this dossier) | `FIXED` (docs + static gate) | Observability / platform |
| Alert catalogue / paging route inventory | `FIXED` in [05-…](05-alert-notification-route-ownership.md) | Observability / platform |
| Production on-call rota / PagerDuty / Slack | `OPEN` | Owner + SRE (human) |
| Measured field SLIs/SLOs under load | `OPEN` | Observability (VG-209) |
| ACM/MSK cutover & live WSS cloud acceptance | `OPEN` | Platform (VG-203 / VG-209) |
| Paid messaging enablement | `OPEN` / gated DISABLED | Product + counsel |

## Explicit non-claims

- Closure of [#9](https://github.com/Suthankan1/voltgrid/issues/9) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Production paging delivery or named human rota
- Metric cardinality load campaigns (Worker A / `#324` lane)
- VG-204 outbox quarantine tip-regression (`#323`) or EXPLAIN plans
- OPS-01 capability UI (`#308`) / frontend journey surfaces already covered by `#301`/`#311`
