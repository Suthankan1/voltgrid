# VG-207 — Observability tip regression (ServiceDown + trace + local AM)

Dated 2026-12-02 (Asia/Colombo). Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen [#9](https://github.com/Suthankan1/voltgrid/issues/9)).

Software-evidence tip pack after the residual wave. Re-verifies representative VG-207 Mac cells already on `main` and adds a static contract gate so ServiceDown wiring, trace/redaction smoke anchors, local Alertmanager null-receiver intake, and low-cardinality meters cannot silently regress. Also restores the emptied `vg-207/README.md` index (#327 accidental wipe).

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `739d22e2cd1400471c58c2638aa4133de9ae3bad` (`#424` lineage; current `origin/main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| ServiceDown pending→firing→recovery | Local Prometheus drill + alerts mount | `verify-service-down-alert-recovery.py` (`03-…`) |
| Traceparent outbox + redaction | Unit/smoke tests | `StationStatusOutboxWriterTracePropagationTests` / correlation + audit redaction (`04-…`) |
| Local AM null receiver | Compose + `local-null` | `observability/local/alertmanager.yml` (`06-…`) |
| Alert → AM delivery | Prometheus→AM drill | `verify-alert-notification-delivery.py` (`09-…`) |
| Cardinality bound | Static Micrometer label gate | `verify-metric-cardinality-labels.py` (`08-…`) |
| Loopback ports / SLI / paging inventory | Static Mac gates | `verify-local-observability-ports.py`, `verify-sli-candidate-inventory.py`, `verify-alert-paging-ownership-inventory.py` |

## Automated evidence

```bash
python3 tests/infrastructure/verify-vg207-observability-contract.py
python3 tests/infrastructure/verify-local-observability-ports.py
python3 tests/infrastructure/verify-alert-paging-ownership-inventory.py
python3 tests/infrastructure/verify-sli-candidate-inventory.py
python3 tests/infrastructure/verify-metric-cardinality-labels.py
python3 tests/infrastructure/verify-service-down-alert-recovery.py
python3 tests/infrastructure/verify-alert-notification-delivery.py
```

## Not claimed

- Production on-call paging / PagerDuty / Slack / paid messaging
- Measured field SLIs/SLOs under load
- Closure of #9 / #64
- Freeze attestation
