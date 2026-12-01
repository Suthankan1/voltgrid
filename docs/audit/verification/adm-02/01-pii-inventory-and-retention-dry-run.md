# ADM-02 PII inventory and retention dry-run

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#18](https://github.com/Suthankan1/voltgrid/issues/18).

## Scope

1. `docs/compliance/data-processing-inventory.md` — field/purpose/retention-class inventory across station, operations, authorization, and observability surfaces. All legal bases and controller/processor roles marked candidate/unverified.
2. Count-only dry-run APIs:
   - `StationDataRetentionService.dryRunPublishedOutboxEvents`
   - `OperationsDataRetentionService.dryRunProcessedReceipts`
3. Integration tests prove dry-run returns the purge candidate count while leaving rows intact. No membership/audit/credential destructive purge.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=StationDataRetentionIntegrationTests test
# BUILD SUCCESS (includes dryRunCountsCandidatesWithoutDeleting)

cd services/operations-service
./mvnw -Dtest=OperationsDataRetentionIntegrationTests test
# BUILD SUCCESS (includes dryRunCountsCandidatesWithoutDeleting)
```

## Not claimed

- Counsel-verified PDPA obligations or lawful bases
- Consent versioning, export/deletion request workflows
- Destructive purge of personal data, audit trails, or backups
- Closure of #18
