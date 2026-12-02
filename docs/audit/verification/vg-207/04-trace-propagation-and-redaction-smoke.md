# VG-207 trace propagation + redaction smoke

Dated 2026-12-02 (Asia/Colombo). Residual observability acceptance for [#9](https://github.com/Suthankan1/voltgrid/issues/9) (Refs only; do not reopen). Programme tracking Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

Mac-local software smoke only:

1. **Trace propagation** — when a W3C span is current, `StationStatusOutboxWriter` persists a `traceparent` carrier into outbox `trace_context` (no secrets in the carrier JSON).
2. **Correlation pattern** — Station `logging.pattern.correlation` exposes MDC `trace_id` / `span_id` placeholders.
3. **Redaction** — reaffirm existing unit coverage that audit metadata and notification payloads redact tokens/secrets (`[REDACTED]`).

Does **not** claim end-to-end Station↔Auth multi-process traces under load, measured SLIs/SLOs, Alertmanager paging ownership, or production OTLP export.

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=StationStatusOutboxWriterTracePropagationTests,ObservabilityCorrelationPatternSmokeTests,AdministrativeAuditServiceTests test

cd ../operations-service
./mvnw -Dtest=NotificationDispatchServiceTests#dispatchesLocalCaptureWhenOptedInAndRedactsSecrets test
```

| Test | Asserts |
| --- | --- |
| `StationStatusOutboxWriterTracePropagationTests.capturesW3cTraceparentFromCurrentContextIntoOutbox` | Active `SpanContext` → outbox `trace_context` JSON contains `traceparent` + trace/span ids; no Bearer/password |
| `StationStatusOutboxWriterTracePropagationTests.leavesTraceContextNullWhenNoActiveSpan` | Empty OTel context → `trace_context` null |
| `ObservabilityCorrelationPatternSmokeTests.stationCorrelationPatternExposesTraceAndSpanMdcKeys` | `application.properties` correlation pattern wires MDC keys |
| `AdministrativeAuditServiceTests.shouldRecordAuditEventAndRedactSensitiveMetadata` | password/apiKey → `[REDACTED]` |
| `NotificationDispatchServiceTests.dispatchesLocalCaptureWhenOptedInAndRedactsSecrets` | payload `token` → `[REDACTED]` |

## Not claimed

- Trace redaction **under load** or multi-service fan-out SLIs
- Measured field SLOs / production paging delivery (ownership inventory: [05-…](05-alert-notification-route-ownership.md))
- Closure of [#9](https://github.com/Suthankan1/voltgrid/issues/9) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Enablement of live commercial / hardware gates
