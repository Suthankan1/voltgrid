# VG-204 same-aggregate outbox claim ordering — tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #6; #6 is closed).

Original cell [#185](https://github.com/Suthankan1/voltgrid/pull/185) / [08-…](08-same-aggregate-outbox-claim-ordering.md) / ADR [0017](../../../adr/0017-same-aggregate-outbox-claim-ordering.md). This residual re-verifies head-of-aggregate `NOT EXISTS` + `FOR UPDATE SKIP LOCKED` on current `main` and adds a static Mac gate so the claim fence / V57 index cannot silently regress.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `88dced17` (`#320` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Locked earlier sibling blocks later same-aggregate claim | Native `findNextUnpublishedForUpdate` `NOT EXISTS` fence | `shouldNotClaimLaterSameAggregateEventWhileEarlierSiblingIsLocked` |
| Quarantined head fences successor; other aggregate eligible | Same claim SQL + quarantine fixture | `shouldBlockSameAggregateSuccessorWhileEarlierHeadIsQuarantined` |
| Partial index for unpublished aggregate heads | `V57__outbox_same_aggregate_claim_ordering.sql` | `idx_outbox_events_aggregate_unpublished` |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=OutboxSameAggregateOrderingIntegrationTests test

python3 tests/infrastructure/verify-vg204-same-aggregate-ordering-contract.py
```

## Coordination

- Avoids `#308` OPS-01 UI.
- Avoids Worker B quarantine tip (`#323` / dossier `13-…`).
- Avoids Worker A cardinality lane.
- Avoids `#314`–`#316` / `#319`–`#322`.

## Not claimed

- Broader poison/DLT load campaigns
- Closure of #6 / #64
- Exactly-once wire delivery
