# ENG-202-11 — Fingerprint HMAC key lifecycle

| Field | Value |
| --- | --- |
| Task | `ENG-202-11` / #588 |
| Parent | #4 |
| Tested SHA | `0147e7abb4025ffadfba87f524ab9966c4d220d1` (signed) |
| Candidate base | `7809cff0fe9413446d93f0ca8fcad63af152d75c` |
| Source of truth | `TokenFingerprintService`, `AuthorizationDecisionService` migration path |

## Acceptance mapping

| Criterion | Implementation | Evidence |
| --- | --- | --- |
| Active key version | `active-key-version` + `token-hmac-key` registered as active; `fingerprint(raw)` uses active version | `TokenFingerprintServiceTests`; `shouldExposeActiveAndLegacyKeyVersions` |
| Previous / legacy keys | `legacy-keys.v1` registered when active ≠ `v1`; `candidateFingerprints` probes all versions | Migration suite with KEY_V1 + KEY_V2 |
| Rotation / migration | Authorize hits active fingerprint first; on miss, legacy fingerprint match → rewrite fingerprint + `keyVersion` to active and save | `shouldTransparentlyMigrateTokenFromLegacyKeyToActiveKey` |
| Fail-closed startup | Blank / insecure-default key with `require-secure-keys=true` → `IllegalStateException`; short key → `IllegalArgumentException` | `shouldFailStartupWhenActiveKeyMissing`; insecure-default + short-key cases |
| Retired key | Legacy-only fingerprints not in configured versions → `UNKNOWN_TOKEN` | `shouldRejectTokenWhenLegacyKeyIsRetired` |

## Commands

```sh
cd services/authorization-service
./mvnw -Dtest=TokenFingerprintServiceTests,TokenFingerprintMigrationTests,AuthorizationDecisionServiceTests,AuthorizationTokenLifecycleServiceTests test
# → 5 + 8 + 5 + 6 = 24 pass / 0 fail / 0 skip (MigrationTests includes new missing-key + version exposure)
```

Artifact: `/opt/cursor/artifacts/eng-202-11-fingerprint.log`

## Changes in this delivery

- `TokenFingerprintMigrationTests` — blank active-key fail-closed + active/legacy version exposure
- Evidence document

## Limitations

- Production secret material is never present in this environment; fail-closed is asserted via constructor guards only.
- Tracker ledger deferred (exclusive writer).
- Independent human review still required.
