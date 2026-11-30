# VG-208 Durable command dispatch

- **Issue**: [#10](https://github.com/Suthankan1/voltgrid/issues/10)
- **Branch**: `remediation/vg-208-durable-dispatch-clean`
- **Base**: `88584e07f636666152d88b76e3098e60ca570b9a`
- **Note**: Replaces draft PR #105. The earlier branch still contains a historical credential-shaped local key literal that Gitleaks scanned; this branch never includes that value.

## What changed

A committed start or stop command is written with a `station_command_dispatches` row in the same database transaction (`V23`). The WebSocket call is sent only after that transaction commits. Rollback removes both rows and sends nothing.

The wire payload, including the RFID `idToken`, is stored as AES-GCM ciphertext (`v1:` + base64). The command JSON keeps `[REDACTED]`. A token is also stored only as an HMAC-SHA256 fingerprint so the same idempotency key with a different token conflicts. The local development key is rejected when the production profile starts.

Recovery claims one unpublished row at a time (`FOR UPDATE SKIP LOCKED`, 30 second claim lease, 3 attempts). A failed send leaves the command `REQUESTED` and recoverable. Exhausted attempts become `UNCERTAIN`, not `REJECTED`. A charger rejection is recorded only for a `CALL_ERROR`, a negative `CALL_RESULT`, or a definitive authorization result (`UNKNOWN_TOKEN`, `INACTIVE_TOKEN`, `EXPIRED_TOKEN`, `STATION_NOT_ALLOWED`). Authorization unavailable does not burn the command into a rejection. Before each send, including a retry, `AuthorizationClient` is checked again so a revoked token is not transmitted.

An immediate `CALL_RESULT` still wins over the later dispatch update. The conditional update changes a command only while it is `REQUESTED`.

Delivery is at-least-once. A crash after the socket write and before the publish commit can send the same OCPP message id again. Exactly-once delivery is not claimed.

Idempotency stays unique per station and key. Station identifiers are the tenant boundary; the command also records the station's organization id when the station has one. A caller who omits `remoteStartId` reuses the original command instead of minting a second identity. Two open commands on one station cannot share a `remoteStartId`.

## Tests

PostgreSQL 18.6 via Testcontainers. No physical charger was contacted.

| Test | Result |
|---|---|
| `StationCommandLifecycleIntegrationTests` | 16 tests, 0 failures. Includes rollback, immediate `CALL_RESULT`, redaction, and disconnect. |
| `StationCommandDispatchRecoveryIntegrationTests` | 7 tests, 0 failures. Covers crash-style send failure and recovery, revoked-token retry, unknown token before send, idempotent start, conflicting token, duplicate open `remoteStartId`, concurrent same key, and concurrent recovery. |
| `CommandDispatchSealerTests` | 2 tests, 0 failures. Ciphertext does not contain the token. |
| `ProductionSecurityConfigurationTests` | 10 tests, 0 failures. The local dispatch key is rejected. |

`mvn test` in `station-service` ran 317 tests. 316 passed. `HistoricalStationMigrationTests.freshInstallValidates` failed because it still expected Flyway version 22. The assertion now expects version 23. Re-running `HistoricalStationMigrationTests` passed 10 tests with 0 failures. The other 307 tests from the full run were not repeated.

## Not claimed

- Physical charger or independent OCPP simulator acceptance.
- Exactly-once delivery.
- A stopped PostgreSQL or Kafka process during recovery. Send failure leaves the committed command recoverable; the database-down case was not executed by stopping PostgreSQL.
- Issue #10 remains open. Draft PR #98 still owns transaction-event correlation and is not replaced by this slice.
