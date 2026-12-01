# VG-204 multi-instance outbox relay ownership

On 2026-12-01 (Asia/Colombo), independent multi-instance Station Service relay ownership was verified on `remediation/vg-204-multi-instance-relay-ownership` from main `460f098`.

Two separate Spring Boot application contexts (`station-relay-a`, `station-relay-b`) share disposable PostgreSQL and Kafka Testcontainers with distinct connection pools and HTTP ports. Relays are disabled on a schedule (`voltgrid.kafka.outbox.relay-enabled=false`); ownership is exercised by calling `OutboxRelayService.relayNext` and by holding `findNextUnpublishedForUpdate` claims inside open transactions.

| Criterion | Evidence | Status |
| --- | --- | --- |
| Exclusive claim across independent contexts | While instance A holds `FOR UPDATE SKIP LOCKED` on an unpublished row, instance B's claim returns empty and cannot publish. After A releases, B claims and publishes once. | PASSED |
| Concurrent publish of distinct events | Two unpublished rows published by A and B concurrently produce distinct Kafka records with matching keys and payloads; both rows receive `published_at`. | PASSED |
| Peer recovery after broker ack + DB rollback | Instance A publishes through Kafka then rolls back the publication marker via the fixture reject trigger. Instance B reclaims the same row and republishes. Kafka retains two offsets for the same key/payload (at-least-once). | PASSED |
| Shutdown releases row lock for peer | An ephemeral third context claims a row, then closes. Instance A then claims and publishes the released row. | PASSED |

Command:

```bash
cd services/station-service
./mvnw -Dtest=OutboxMultiInstanceRelayOwnershipIntegrationTests test
```

Result: `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0` (≈9.8 s).

This slice does not change production relay code. Existing `SKIP LOCKED` claim semantics already enforce exclusive ownership; the gap closed here is durable evidence that ownership holds across independent Spring contexts, not only concurrent threads in one context (`OutboxClaimConcurrencyIntegrationTests`).

Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6).
