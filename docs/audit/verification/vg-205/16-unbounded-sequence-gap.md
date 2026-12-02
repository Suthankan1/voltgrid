# VG-205 — Unbounded sequence-gap completeness status

Dated 2026-12-02 (Asia/Colombo). Refs [#7](https://github.com/Suthankan1/voltgrid/issues/7) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #7).

Closes the **software** residual from VG-201 BUG-001 follow-up ([08-remaining-risks-and-follow-ups.md](../vg-201/08-remaining-risks-and-follow-ups.md)): when missing-sequence enumeration hits the safe bound, completeness must not look `COMPLETE` or like a precise `INCOMPLETE` list.

## Change

| Item | Delivery |
|---|---|
| Distinct status | `TransactionDataStatus.UNBOUNDED_SEQUENCE_GAP` (Java + GraphQL) |
| Fail-closed rule | Truncated enumeration → `UNBOUNDED_SEQUENCE_GAP` (never `COMPLETE`) |
| SQL view | `transaction_integrity_status` (V60) uses the same ≥10_000 missing bound |
| Bounded sample | First `10_000` missing sequence numbers still returned as a sample |
| Operator Web | Type, filter option, completeness display, API validation |

## Tests

```bash
cd services/station-service
./mvnw -Dtest=TransactionCompletenessServiceTests,TransactionIntegrityViewIntegrationTests test
```

Focused unit cell: `shouldBoundMissingSequencesAndMarkUnboundedWhenRangeExceedsSafeLimit`.
IT cells: massive gap + `Integer.MAX_VALUE` high-water mark → `UNBOUNDED_SEQUENCE_GAP`.

## Not claimed

- Closure of [#7](https://github.com/Suthankan1/voltgrid/issues/7) / [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Pagination of missing intervals beyond the sample bound
- Owner-approved retention purge / freeze attestation
