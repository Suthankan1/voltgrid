# VG-207 local Alertmanager null-receiver

Dated 2026-12-02 (Asia/Colombo). Residual observability acceptance for [#9](https://github.com/Suthankan1/voltgrid/issues/9) (Refs only; do not reopen). Programme tracking Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

Follow-up to [05-alert-notification-route-ownership.md](05-alert-notification-route-ownership.md): closes the **local** Alertmanager gap with a loopback-bound null receiver. Does **not** claim production paging, PagerDuty/Slack delivery, or paid messaging.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `6de24db805c8d648c159063ef2cb8282dc149fca` (`#305` on `main`) |

## What landed

| Change | Path | Purpose |
| --- | --- | --- |
| Alertmanager service | `observability/local/compose.yaml` | `prom/alertmanager:v0.28.1` on `127.0.0.1:9093` |
| Null receiver config | `observability/local/alertmanager.yml` | Default route → `local-null` (no email/Slack/PagerDuty/webhook) |
| Prometheus fan-out | `observability/local/prometheus.yml` | `alerting.alertmanagers` → `alertmanager:9093` |
| Port gate | `tests/infrastructure/verify-local-observability-ports.py` | Expects Alertmanager loopback publish |
| Ownership gate | `tests/infrastructure/verify-alert-paging-ownership-inventory.py` | Requires AM + forbids egress receiver keys |

## Automated evidence

```bash
python3 tests/infrastructure/verify-local-observability-ports.py
# All five local observability endpoints publish on IPv4 loopback.

python3 tests/infrastructure/verify-alert-paging-ownership-inventory.py
# Alert catalogue OK; Prometheus→Alertmanager wired; local-null receiver (no egress).
```

## Disposition

| Item | Disposition | Owner |
| --- | --- | --- |
| Local Alertmanager + null receiver (this dossier) | `FIXED` (compose + static gates) | Observability / platform |
| Local Prometheus→Alertmanager notification delivery | `FIXED` in [09-…](09-alert-notification-local-delivery.md) | Observability / platform |
| Production paging rota / PagerDuty / Slack | `OPEN` | Owner + SRE (human) |
| Paid SMS / email / push | DISABLED (OPS-03) | Product + counsel |
| Measured field SLOs / error budgets under load | `OPEN` (candidate catalogue in [07-…](07-sli-candidate-inventory.md)) | Observability |

## Explicit non-claims

- Closure of [#9](https://github.com/Suthankan1/voltgrid/issues/9) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Production on-call page success or remote notification delivery
- IdP HTTPS egress / Trivy prefix-list (`#306`)
- VG-205 release-freeze restore drill (`#307`)
- OPS-01 operator remote-command capability UI (Worker C)
