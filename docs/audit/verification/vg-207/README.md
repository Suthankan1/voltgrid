# VG-207 Verification

This directory contains verification evidence for Milestone **VG-207: Observability, SRE and recovery readiness** ([Issue #9](https://github.com/Suthankan1/voltgrid/issues/9)). Programme tracking Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #9).

## Reports

- [02-observability-sre-and-recovery-readiness.md](02-observability-sre-and-recovery-readiness.md) — Low-cardinality Prometheus metrics, Actuator scrape targets, MDC trace context logging, Prometheus alert rules for critical failure modes, and loopback port isolation verification.
- [03-service-down-alert-recovery.md](03-service-down-alert-recovery.md) — Automated ServiceDown pending/firing/recovery drill and local alerts.yml compose mount.
- [04-trace-propagation-and-redaction-smoke.md](04-trace-propagation-and-redaction-smoke.md) — Outbox W3C traceparent capture + correlation pattern + redaction smoke (no load/SLO claim; does not close #9).
- [05-alert-notification-route-ownership.md](05-alert-notification-route-ownership.md) — Alert catalogue + ownership inventory; paid messaging DISABLED.
- [06-local-alertmanager-null-receiver.md](06-local-alertmanager-null-receiver.md) — Local Alertmanager on loopback with `local-null` receiver (no egress paging).
- [07-sli-candidate-inventory.md](07-sli-candidate-inventory.md) — Micrometer SLI candidates + alert hooks (no measured load/SLO claim).
- [08-metric-cardinality-bounded-load.md](08-metric-cardinality-bounded-load.md) — Micrometer `voltgrid.*` label cardinality Mac gate (no measured SLO).
- [08-sre-recovery-runbook-ownership.md](08-sre-recovery-runbook-ownership.md) — Alert→runbook ownership inventory refresh (no rota claim).
- [09-alert-notification-local-delivery.md](09-alert-notification-local-delivery.md) — Prometheus→Alertmanager local delivery drill (`local-null`; no production page).
- [10-observability-tip-regression.md](10-observability-tip-regression.md) — Tip re-verification of ServiceDown + trace/redaction + local AM intake + cardinality; static Mac gate.
