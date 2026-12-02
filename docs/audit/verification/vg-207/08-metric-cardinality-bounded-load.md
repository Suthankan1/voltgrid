# VG-207 — Metric cardinality bounded under synthetic load

- **Refs**: [#64](https://github.com/Suthankan1/voltgrid/issues/64), [#9](https://github.com/Suthankan1/voltgrid/issues/9) only (non-closing; do not reopen #9)
- **Main tip at evidence**: `4bd9e310` (`4bd9e31067271fe6bfb47681f09183780e2cef5b`) — post `#335`/`#348`
- **When**: 2026-12-02 10:47 Asia/Colombo
- **Companion to**: [07-sli-candidate-inventory.md](07-sli-candidate-inventory.md), ADR [0015](../../../adr/0015-observability-sre-and-recovery-readiness.md)

Closes the **Mac-executable** portion of “metric cardinality under load” without claiming VG-209 5k-station or measured field SLOs.

## Cells

| Cell | Result |
| --- | --- |
| Static: voltgrid meter tags only `status` / `reason` (no station/token/transaction/message/user/org keys) | **Pass** |
| Synthetic load: 500 distinct station+RFID identifiers → OCPP/auth counters remain **1 series** each | **Pass** |
| Negative control: tagging by `stationId` explodes to 50 series | **Pass** (documents failure mode) |

## Evidence

```bash
python3 tests/infrastructure/verify-metric-cardinality-labels.py
# Metric cardinality label checks passed (...)

cd services/station-service
./mvnw -Dtest=MetricCardinalityBoundedLoadTests test
# Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
```

Production call sites exercised by the static gate include:

- `voltgrid.ocpp.messages.received` — `status` ∈ {success, oversize, invalid_frame}
- `voltgrid.ocpp.handshake_failures` — `reason` ∈ {insecure_transport, invalid_subprotocol, not_found, unauthorized}
- `voltgrid.authorization.decisions` — `status` = decision enum name
- Unlabeled timers/gauges (`voltgrid.authorization.duration`, outbox depths, active connections, projection lag)

## Not claimed

- Measured production SLOs / error budgets under load
- 5k-station VG-209 load campaign
- Closure of #9 / #64
- OPS-01 UI (`#308`), Worker C BFF/`#319`, Worker B quarantine/DLT
