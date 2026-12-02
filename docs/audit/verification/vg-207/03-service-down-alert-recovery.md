# VG-207 ServiceDown alert fire and recovery

Dated 2026-12-01 (Asia/Colombo). Residual observability acceptance for [#9](https://github.com/Suthankan1/voltgrid/issues/9) (Refs only; do not reopen).

## Scope

1. Mount `observability/local/alerts.yml` into the local Prometheus compose service (previously referenced by `prometheus.yml` but not mounted).
2. Automated isolated drill `tests/infrastructure/verify-service-down-alert-recovery.py`:
   - Prometheus `v3.13.3` with 2s scrape/evaluation
   - Drill rule `up{job="drill-target"} == 0` with `for: 10s` (same expression family as checked-in `ServiceDown`; shortened duration for automation)
   - Missing target → pending → firing
   - Start loopback metrics target → alert clears and `up=1`

## Evidence

```bash
python3 tests/infrastructure/verify-service-down-alert-recovery.py
# ServiceDown entered pending while the drill target was down.
# ServiceDown entered firing after the for-duration.
# ServiceDown cleared after the drill target recovered; up=1.
# Local Prometheus compose mounts alerts.yml on loopback.
```

Alertmanager intake for a firing alert is covered separately in [09-alert-notification-local-delivery.md](09-alert-notification-local-delivery.md). No paid monitoring or production SLO claim here.

## Not claimed

- Production on-call paging delivery (local null receiver in [06-…](06-local-alertmanager-null-receiver.md); AM intake drill in [09-…](09-alert-notification-local-delivery.md); production rota still OPEN)
- Full application-outage drills for every checked-in rule
- Trace redaction under load and measured field SLIs
- Closure of #9
