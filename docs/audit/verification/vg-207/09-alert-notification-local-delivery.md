# VG-207 alert notification local delivery

Dated 2026-12-02 (Asia/Colombo). Residual observability acceptance for [#9](https://github.com/Suthankan1/voltgrid/issues/9) (Refs only; do not reopen). Programme tracking Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

Closes the **Mac-executable** gap left by [03-service-down-alert-recovery.md](03-service-down-alert-recovery.md): that drill proved Prometheus pending→firing→recovery but explicitly **did not** claim Alertmanager notification delivery. This cell proves a firing alert is **delivered into** local Alertmanager on the `local-null` route. It does **not** claim production paging, PagerDuty/Slack, or paid messaging.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `d479615b` (`d479615b04015ca1207ae4a162098d2a0bba8928`) — current `main` tip |
| Prometheus | `prom/prometheus:v3.13.3` |
| Alertmanager | `prom/alertmanager:v0.28.1` |

## What this cell proves

```bash
python3 tests/infrastructure/verify-alert-notification-delivery.py
```

| Check | Result | Notes |
| --- | --- | --- |
| Local compose/prometheus/alertmanager wiring | **PASS** (static) | `alertmanager:9093`, `local-null`, no egress receiver keys |
| Drill alert pending → firing in Prometheus | **PASS** | Controlled `vector(1)==1` rule (`for: 5s`) |
| Alertmanager `/api/v2/alerts` receives `ServiceDown` | **PASS** | Delivery into AM; receiver remains `local-null` |

Companions: ownership inventory [05-…](05-alert-notification-route-ownership.md), null-receiver [06-…](06-local-alertmanager-null-receiver.md).

## Disposition

| Item | Disposition | Owner |
| --- | --- | --- |
| Local Prometheus→Alertmanager notification delivery (this dossier) | `FIXED` (Mac continuous drill) | Observability / platform |
| Production paging rota / PagerDuty / Slack | `OPEN` | Owner + SRE (human) |
| Paid SMS / email / push | DISABLED (OPS-03) | Product + counsel |
| Measured field SLOs under load | `OPEN` | Observability (VG-209) |

## Explicit non-claims

- Closure of [#9](https://github.com/Suthankan1/voltgrid/issues/9) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Production on-call page success or remote notification delivery
- Enablement of paid notification providers
- Worker B membership tip (`#330`) / Worker C runbook (`#327`) / IaC lanes
