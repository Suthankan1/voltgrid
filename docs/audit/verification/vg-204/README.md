# VG-204 Verification Evidence

This directory contains verification evidence for **[VG-204][P0] Distributed reliability, ordering and outbox recovery** (issue [#6](https://github.com/Suthankan1/voltgrid/issues/6)).

## Artifacts

1. [01-outbox-acknowledgement-recovery.md](./01-outbox-acknowledgement-recovery.md): Broker acknowledgement followed by database rollback retains committed event and leaves Kafka send retry budget intact.
2. [02-distributed-reliability-ordering-and-fencing.md](./02-distributed-reliability-ordering-and-fencing.md): Verification evidence covering:
3. [03-station-disconnect-fence.md](./03-station-disconnect-fence.md): Station disconnect fencing follow-up evidence.
4. [04-multi-instance-relay-ownership.md](./04-multi-instance-relay-ownership.md): Two independent Station Service Spring contexts share PostgreSQL/Kafka; `SKIP LOCKED` exclusive claim, concurrent publish, peer recovery after ack+rollback, and lock release on shutdown.
5. [05-dual-context-connection-fencing.md](./05-dual-context-connection-fencing.md): Dual Spring-context connection-generation fencing — stale disconnect, stale frame, concurrent registration, and superseded `sendCall` refusal.
6. [06-multi-instance-membership-revocation.md](./06-multi-instance-membership-revocation.md): Revoke/downgrade on one Station context denies the same bearer on a peer context.
7. [07-fault-injection-matrix.md](./07-fault-injection-matrix.md): Consolidated fault-injection matrix including live Kafka pause/recover; cites acknowledgement-recovery and residual open cells.
8. [08-same-aggregate-outbox-claim-ordering.md](./08-same-aggregate-outbox-claim-ordering.md): BUG-006 residual — head-of-aggregate claim under `SKIP LOCKED` so E2 cannot leapfrog locked/unpublished E1 while E3 on another aggregate remains eligible.
9. [09-scheduled-multi-instance-relay.md](./09-scheduled-multi-instance-relay.md): Dual Spring contexts with real `OutboxRelayScheduler`s — same-aggregate order under concurrent polls; surviving scheduler drains after peer death.
10. [10-outbox-retry-quarantine-replay.md](./10-outbox-retry-quarantine-replay.md): Natural scheduler backoff under broker pause; durable quarantine; platform-admin single-event replay with administrative audit.
11. [11-dlt-unavailable-and-tenant-receipt-integrity.md](./11-dlt-unavailable-and-tenant-receipt-integrity.md): Consumer DLT publish failure fails closed; cross-tenant updates preserve projection and do not commit receipts.
12. [12-dlt-unavailable-tip-regression.md](./12-dlt-unavailable-tip-regression.md): Tip re-verification of DLT fail-closed + tenant receipt integrity after GraphQL/residual wave; static Mac gate.
13. [13-outbox-retry-quarantine-tip-regression.md](./13-outbox-retry-quarantine-tip-regression.md): Tip re-verification of outbox backoff / quarantine / authorized replay; static Mac gate.
14. [14-same-aggregate-outbox-ordering-tip-regression.md](./14-same-aggregate-outbox-ordering-tip-regression.md): Tip re-verification of head-of-aggregate claim fence + V57 index; static Mac gate (`verify-vg204-same-aggregate-ordering-contract.py`).
15. [15-multi-instance-membership-revoke-tip-regression.md](./15-multi-instance-membership-revoke-tip-regression.md): Tip re-verification of dual-context membership revoke/downgrade on shared PostgreSQL; static Mac gate.
16. [16-equal-timestamp-unsequenced-fail-closed.md](./16-equal-timestamp-unsequenced-fail-closed.md): BUG-010 residual — reject equal wall-clock timestamps when no causal sequence is present.
17. [17-liveness-status-sequence-emit.md](./17-liveness-status-sequence-emit.md): Liveness stale-offline preserves generation and emits positive `statusSequenceNumber`.
18. [18-generation-frame-toctou.md](./18-generation-frame-toctou.md): Generation-check → frame-process TOCTOU — peer reconnect mid-frame fails closed with no durable `lastSeenAt` side effect.
19. [19-dispatch-peer-session-defer.md](./19-dispatch-peer-session-defer.md): Do not UNCERTAIN-poison when fencing shows ONLINE+generation but the live socket is not local; dual-context real-handler drain when peer holds the WS.
20. [20-fencing-causal-tip-regression.md](./20-fencing-causal-tip-regression.md): Tip re-verification of dual-context fencing + equal-timestamp causal / BUG-010 fail-closed; static Mac gate.
21. [21-status-event-positive-sequence.md](./21-status-event-positive-sequence.md): Emit-side fail-closed — station `StationStatusChangedEvent` requires positive `sequenceNumber`.
