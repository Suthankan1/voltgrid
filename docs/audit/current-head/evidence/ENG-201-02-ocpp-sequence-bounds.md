# ENG-201-02 — OCPP sequence-number bounds

**Task:** ENG-201-02 / [#571](https://github.com/Suthankan1/voltgrid/issues/571)  
**Observation UTC:** 2026-12-06T05:50:00Z  
**Audited main / candidate base:** `92ae26d3e81b3fb4468ea0365a5b9d1817d961e6` (+ Group B tip)  

## Acceptance

| Case | Expected | Evidence |
| --- | --- | --- |
| Minimum accepted (`0`) | CALLRESULT | existing Started event tests |
| Ordinary | CALLRESULT | lifecycle tests |
| Maximum accepted (`1_000_000`) | CALLRESULT | `shouldAcceptTransactionEventWithMaxAllowedSeqNo` |
| Negative | FormatViolation CALLERROR | `shouldRejectTransactionEventWithNegativeSeqNo` |
| Max+1 (`1000001`) | FormatViolation | `shouldRejectTransactionEventWithSeqNoExceedingLimit` |
| Integer.MAX_VALUE | FormatViolation | `shouldRejectTransactionEventWithMaxIntegerSeqNo` |
| Missing `seqNo` | FormatViolation; no mutation | `shouldRejectTransactionEventWithMissingSeqNo` |
| Wrong JSON type (string) | fail-closed `IllegalArgumentException` / Invalid OCPP JSON; no mutation | `shouldRejectTransactionEventWithNonNumericSeqNo` |

Ingress check: `OcppMessageProcessor.isValid(TransactionEventRequest)` requires `seqNo != null && >=0 && <= 1_000_000`.

## Test commands

```text
cd services/station-service
./mvnw -Dtest=OcppMessageProcessorTests,TransactionCompletenessServiceTests test
```

**Result (this agent run):** OcppMessageProcessorTests **34** tests, Completeness **12** tests — 0 failures (see `/opt/cursor/artifacts/eng-201-groupb-final-tests.log` after retest).

## Limits

- Retransmission / out-of-order acceptance is owned by transaction service tests (not strict next-seq).
- WebSocket transport mapping of parse `IllegalArgumentException` to wire CALLERROR is covered by handler/integration paths outside this focused suite.
