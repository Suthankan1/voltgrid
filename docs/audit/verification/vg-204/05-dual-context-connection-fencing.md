# VG-204 dual-context station connection fencing

On 2026-12-01 (Asia/Colombo), independent dual Spring-context connection-generation fencing was verified on `cursor/vg-204-dual-context-connection-fencing` from main `333ac5e` (after PR #123).

Two Station Service application contexts (`station-fence-a`, `station-fence-b`) share disposable PostgreSQL and Kafka with distinct connection pools, distinct `OcppWebSocketHandler` beans, and distinct in-memory session maps. This supersedes the single-JVM two-handler fixture documented in `03-station-disconnect-fence.md` for the multi-instance reconnect bar established by PR #123.

| Criterion | Evidence | Status |
| --- | --- | --- |
| Stale disconnect on peer context is fenced | Connect on A → reconnect on B (generation bumps) → close A → station stays ONLINE; close B → OFFLINE with disconnect cleanup | PASSED |
| Stale frame on peer context terminates session | Heartbeat on superseded A session after B reconnect closes with `POLICY_VIOLATION` | PASSED |
| Concurrent `registerConnection` across contexts | Distinct generations; durable row holds `max(genA, genB)` | PASSED |
| `sendCall` refuses superseded peer session | A returns false after B owns the active generation; B returns true | PASSED |

Command:

```bash
cd services/station-service
./mvnw -Dtest=DualContextStationConnectionFencingIntegrationTests test
```

Result: `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0` (≈9.1 s).

No production code change. Remaining VG-204 residual items (membership revocation across instances, live broker/DB outage drills, DLT-unavailable, shared operator sessions, operator runbook control plane) stay open as separate slices. Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6).
