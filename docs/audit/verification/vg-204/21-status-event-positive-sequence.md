# VG-204 — Station status event positive sequence (emit-side)

Dated 2026-12-02 (Asia/Colombo). Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen [#6](https://github.com/Suthankan1/voltgrid/issues/6)).

Emit-side companion to tip `16-equal-timestamp-unsequenced-fail-closed` / `17-liveness-status-sequence-emit`. Production connectivity/liveness writers already pass a positive `statusSequenceNumber`; this cell removes the station-service `StationStatusChangedEvent` overloads that defaulted `sequenceNumber` to `0` and rejects non-positive values in the compact constructor so new emit paths cannot silently publish unsequenced status flips.

Operations-service consumer/parser still accepts legacy `sequenceNumber=0` for historical Kafka payloads (projection equal-timestamp fail-closed remains tip `16`).

Numbered **21** because open foundation cells reserve `18`–`20`.

## Change

| Item | Delivery |
|---|---|
| Event | Require `sequenceNumber > 0`; drop zero-default convenience overloads |
| Tests | Unit coverage for reject-0/-1; outbox writer tests pass explicit positive sequence |

## Tests

```bash
cd services/station-service
./mvnw -Dtest=StationStatusChangedEventTests,StationStatusOutboxWriterTests,StationStatusOutboxWriterTracePropagationTests test
```

## Not claimed

- Operations consumer rejecting legacy seq=0 (would break tip `16` mixed delivery)
- Closure of #6 / #64
- Freeze attestation
