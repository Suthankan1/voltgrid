# VG-207 SLI candidate inventory (no load claim)

Dated 2026-12-02 (Asia/Colombo). Residual observability acceptance for [#9](https://github.com/Suthankan1/voltgrid/issues/9) (Refs only; do not reopen). Programme tracking Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

Closes the **Mac-documentable** portion of “measured field SLIs/SLOs” left open in [06-local-alertmanager-null-receiver.md](06-local-alertmanager-null-receiver.md): catalogues in-repo Micrometer instruments as **SLI candidates** and ties them to local alert expressions. Does **not** claim measured production SLOs, error budgets under load, or 5k-station campaigns (VG-209).

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332f9bd59be5ce7e8dc4f86c1ff125ac493` (`#307` on `main`; includes `#309`) |

## SLI candidates (instrumented on main)

| Candidate SLI | Micrometer name | Service | Instrument | Bound labels (allowed) | Alert hook (local) |
| --- | --- | --- | --- | --- | --- |
| Authorization decision availability | `voltgrid.authorization.decisions` | authorization | Counter | `status` enum | — (feed for future ratio SLI) |
| Authorization decision latency | `voltgrid.authorization.duration` | authorization | Timer | none | — |
| Operations projection apply | `voltgrid.operations.projection.applied` | operations | Counter | `status` | — |
| Operations projection lag | `voltgrid.operations.projection.lag_seconds` | operations | Gauge | none | `OperationsProjectionLagHigh` |
| OCPP active sessions | `voltgrid.ocpp.active_connections` | station | Gauge | none | — |
| OCPP message intake | `voltgrid.ocpp.messages.received` | station | Counter | `status` | — |
| OCPP handshake failures | `voltgrid.ocpp.handshake_failures` | station | Counter | `reason` | `OcppHandshakeFailureRateHigh` |
| Charging session duration | `voltgrid.transaction.duration` | station | Timer | none | — |
| Outbox unpublished depth | `voltgrid.outbox.unpublished` | station | Gauge | none | `StationRelayLagHigh` |
| Outbox quarantine depth | `voltgrid.outbox.quarantined` | station | Gauge | none | `StationQuarantinedEventsDetected` |
| Process up | Prometheus `up` | scrape target | — | `job` / `service` | `ServiceDown` |

## Cardinality posture

Per ADR 0015 / `02-…`: candidates must **not** label by raw token, RFID, transaction id, or unbounded station identifiers. This inventory only lists instruments already using bounded enums (`status`, `reason`) or unlabeled gauges/timers.

## Automated Mac evidence

```bash
python3 tests/infrastructure/verify-sli-candidate-inventory.py
```

Asserts each Micrometer name appears under `services/*/src/main/**`, and each alert expression in `observability/local/alerts.yml` references a known Prometheus-sanitized metric (`voltgrid_*` / `up`).

## Disposition

| Item | Disposition | Owner |
| --- | --- | --- |
| In-repo SLI candidate catalogue + static gate (this dossier) | `FIXED` | Observability / platform |
| Measured field SLOs / error budgets under load | `OPEN` (cardinality bound under synthetic load in [08-…](08-metric-cardinality-bounded-load.md); 5k still VG-209) | Observability |
| Production paging rota | `OPEN` | Owner + SRE |
| Paid notification providers | DISABLED | Product + counsel |

## Explicit non-claims

- Closure of [#9](https://github.com/Suthankan1/voltgrid/issues/9) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Measured production SLIs/SLOs or 5k-station load evidence
- OPS-01 operator UI (`#308`) or DRV-01 driver shell UI (Worker C)
