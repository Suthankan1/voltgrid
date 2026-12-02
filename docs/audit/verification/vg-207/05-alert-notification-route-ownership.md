# VG-207 alert / notification route ownership inventory

Dated 2026-12-02 (Asia/Colombo). Residual observability acceptance for [#9](https://github.com/Suthankan1/voltgrid/issues/9) (Refs only; do not reopen). Programme tracking Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

Addresses the **Mac-documentable** portion of “notification route ownership / paging delivery” left open in [03-service-down-alert-recovery.md](03-service-down-alert-recovery.md) and [04-trace-propagation-and-redaction-smoke.md](04-trace-propagation-and-redaction-smoke.md). Recovery **action** ownership (which runbook an operator follows) is inventoried separately in [08-sre-recovery-runbook-ownership.md](08-sre-recovery-runbook-ownership.md). Does **not** claim production paging, paid SMS/email/push, or measured SLOs.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `6c8903beab0f69896970029e0e8dc3d46467c7af` (`#303` on `main`) |

## What is on main today

| Layer | Evidence | Ownership / delivery status |
| --- | --- | --- |
| Prometheus alert **rules** | `observability/local/alerts.yml` mounted into Prometheus via `compose.yaml` | Rules evaluate locally; see `03-…` ServiceDown drill |
| Alertmanager **routing / paging** | Local null receiver on `127.0.0.1:9093` — see [06-…](06-local-alertmanager-null-receiver.md) | Local route **FIXED**; production paging rota still **OPEN** |
| Operator product notifications (OPS-03) | `NotificationDispatchService` — `PaidMessagingProviderMode.DISABLED`; local capture / outbox only | Local capture owner: Operations maintainers; **no** remote delivery claim |
| Paid SMS / email / push | Explicitly DISABLED in code + GraphQL status views | Remains DISABLED until cost/consent approval |
| Production on-call / PagerDuty / Slack | Not configured in-repo | **OPEN** — human SRE / owner gate (VG-209 adjacent) |

## Checked-in alert catalogue (local rules)

| Alert | Severity | Intended first responder (inventory) | Delivery path today |
| --- | --- | --- | --- |
| `ServiceDown` | critical | Platform on-call (unset) | Prometheus → local Alertmanager `local-null` (no page) |
| `StationRelayLagHigh` | warning | Station maintainers | Prometheus → local Alertmanager `local-null` |
| `StationQuarantinedEventsDetected` | critical | Station / ops replay owner | Prometheus → local Alertmanager `local-null` |
| `OcppHandshakeFailureRateHigh` | warning | Station / OCPP | Prometheus → local Alertmanager `local-null` |
| `OperationsProjectionLagHigh` | warning | Operations maintainers | Prometheus → local Alertmanager `local-null` |

“Intended first responder” is an **inventory placeholder** until a human names a rota. It does not create a page.

## Automated Mac evidence

```bash
python3 tests/infrastructure/verify-alert-paging-ownership-inventory.py
```

The script asserts:

1. `alerts.yml` defines the five named alerts with severity labels.
2. `prometheus.yml` loads `/etc/prometheus/alerts.yml` and targets `alertmanager:9093`.
3. Local compose mounts `alerts.yml` + runs Alertmanager on `127.0.0.1:9093` with `local-null`.
4. `alertmanager.yml` forbids egress receiver keys (email/Slack/PagerDuty/webhook/…).
5. `NotificationDispatchService` keeps `PAID_PROVIDER_MODE = DISABLED`.

## Disposition

| Item | Disposition | Owner |
| --- | --- | --- |
| In-repo alert catalogue + ownership inventory (this dossier) | `FIXED` (docs + static gate) | Observability / platform |
| Local Alertmanager + null receiver | `FIXED` in [06-…](06-local-alertmanager-null-receiver.md) | Observability / platform |
| Local alert notification delivery into Alertmanager | `FIXED` in [09-…](09-alert-notification-local-delivery.md) | Observability / platform |
| Production paging rota / PagerDuty / Slack | `OPEN` | Owner + SRE (human) |
| Measured field SLIs/SLOs under load | `OPEN` | Observability (not this PR) |
| Paid messaging enablement | `OPEN` / gated DISABLED | Product + counsel |

## Explicit non-claims

- Closure of [#9](https://github.com/Suthankan1/voltgrid/issues/9) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Production Alertmanager delivery or on-call page success
- Enablement of paid notification providers
- IdP HTTPS egress / Trivy prefix-list work (Worker C lane)
- VG-205 retention purge policy register (Worker A lane)
