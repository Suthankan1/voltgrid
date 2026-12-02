

## Reports

- [02-ocpp-meter-values-and-command-lifecycle.md](02-ocpp-meter-values-and-command-lifecycle.md) — Standalone MeterValues ingestion with EVSE/connector provenance, RFC3339 timezone offset handling, decimal unit normalization, duplicate deduplication, outbound CALL correlation, and command state machine (`REQUESTED`, `PENDING`, `ACCEPTED`, `REJECTED`, `TIMED_OUT`, `UNCERTAIN`, `OBSERVED`).
- [03-remediation-command-and-meter-lifecycle.md](03-remediation-command-and-meter-lifecycle.md) — Comprehensive remediation of confirmed command correlation, uncommitted dispatch, idToken redaction, terminal protection, multiplier bounds, distinct location deduplication, and bounded tenant pagination defects.
- [04-transaction-event-correlation.md](04-transaction-event-correlation.md) — Command observation, equipment and transaction checks, and OCPP Edition 4 event variants.
- [04-durable-command-dispatch.md](04-durable-command-dispatch.md) — Committed RequestStartTransaction and RequestStopTransaction commands survive a crash before WebSocket dispatch. Wire payloads are sealed, raw RFID tokens are not stored, and delivery is at-least-once.
- [05-timeout-and-reconnect-matrix.md](05-timeout-and-reconnect-matrix.md) — Expired commands become TIMED_OUT (not Rejected), late responses are ignored, and reconnect recovery stops after timeout.
- [08-simulator-timeout-reconnect-matrix.md](08-simulator-timeout-reconnect-matrix.md) — Live OCPP WebSocket simulator: PENDING timeout → TIMED_OUT (late Accepted ignored); disconnect → UNCERTAIN (late Accepted ignored).
- [22-simulator-timeout-reconnect-requested-matrix.md](22-simulator-timeout-reconnect-requested-matrix.md) — Live WS REQUESTED abandon/reconnect + expire-during-auth residual (extends 08).
- [09-missing-auth-client-fail-closed.md](09-missing-auth-client-fail-closed.md) — Secure require-auth rejects RequestStartTransaction when AuthorizationClient bean is absent.
- [10-simulator-auth-out-of-order-matrix.md](10-simulator-auth-out-of-order-matrix.md) — Live WS: AuthorizationClient reject before CALL; late Accepted after Rejected ignored; OOO Ended TransactionEvent.
- [11-simulator-meter-rfc3339-matrix.md](11-simulator-meter-rfc3339-matrix.md) — Live WS MeterValues RFC3339 offset + unit normalization + duplicate idempotency.
- [12-dispatch-crash-window-dual-context.md](12-dispatch-crash-window-dual-context.md) — Atomic command+dispatch complete; dual-context orphan cleanup without resend.
- [13-multiprocess-dispatch-ownership.md](13-multiprocess-dispatch-ownership.md) — Dual-context concurrent recoverNext sends once; active claim blocks peer.
- [14-stop-ownership-before-dispatch.md](14-stop-ownership-before-dispatch.md) — RequestStop refused unless station owns ACTIVE tx or Accepted/Observed remote-start.
- [15-remote-start-id-allocator.md](15-remote-start-id-allocator.md) — Per-station DB counter for remoteStartId (no ThreadLocalRandom).
- [16-auth01-token-idempotency-revocation.md](16-auth01-token-idempotency-revocation.md) — Token fingerprint safe backfill + live WS INACTIVE_TOKEN reject.
- [17-simulator-observed-lifecycle.md](17-simulator-observed-lifecycle.md) — Live WS: Accepted CALLRESULT is not charging; matching Started/Ended TransactionEvent → OBSERVED (start + stop).
- [18-simulator-malformed-oversize-matrix.md](18-simulator-malformed-oversize-matrix.md) — Live WS malformed/invalid close; FormatViolation keeps session; oversize reject.
- [19-scheduled-dispatch-drain-dual-context.md](19-scheduled-dispatch-drain-dual-context.md) — Dual-context StationCommandDispatchScheduler drain (no manual recoverNext).
- [20-simulator-auth-revoke-retry-matrix.md](20-simulator-auth-revoke-retry-matrix.md) — Live WS revoke-on-retry before CALL + late Accepted after auth-revoke ignored (dossier-08 companion after #192).
- [21-scheduled-dispatch-peer-death-drain.md](21-scheduled-dispatch-peer-death-drain.md) — Surviving StationCommandDispatchScheduler drains after peer context death (companion to `19-…`).
- [23-simulator-pending-late-accepted-matrix.md](23-simulator-pending-late-accepted-matrix.md) — Live WS PENDING → Accepted (not charging); duplicate/late error ignored; stale TIMED_OUT Accepted isolation.
- [24-simulator-live-ws-credential-revoke.md](24-simulator-live-ws-credential-revoke.md) — Live WS mid-session station credential revoke → POLICY_VIOLATION + audit CREDENTIAL_REVOKED (VG-202 R.5).
- [25-core-simulator-tip-regression.md](25-core-simulator-tip-regression.md) — Tip re-verification of core live-WS + scheduled drain cells; static Mac gate.
