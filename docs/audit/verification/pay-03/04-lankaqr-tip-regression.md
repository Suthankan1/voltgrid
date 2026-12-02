# PAY-03 — LANKAQR tip regression (live capture DISABLED)

Dated 2026-12-02 (Asia/Colombo). Refs [#49](https://github.com/Suthankan1/voltgrid/issues/49) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #49).

Original cells [01-…](01-lankaqr-foundation.md), [02-…](02-jpa-lankaqr-store.md), [03-…](03-lankaqr-graphql-surface.md). Re-verifies sandbox LANKAQR/ad-hoc QR intents on tip with **gates DISABLED**: `LankaQrCaptureMode.DISABLED`, `liveCaptureAllowed=false`, `live_capture_authorized=FALSE`. `CommercialActivationGate` unwired.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `926aea895ff796a624aa873eb6ce68c070866be5` (`926aea89` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Live capture hard-DISABLED | `LankaQrService.CAPTURE_MODE` | Unit + static gate |
| Status gate | `LankaQrStatusView.current` → liveCaptureAllowed=false | Static gate |
| DB constraint | `live_capture_authorized = FALSE` | Migration |
| Sandbox-only mutations | `createSandboxLankaQrIntent` / `expireLankaQrIntent` | GraphQL tests |
| Operator policy | `mayCallLiveAcquirer() === false` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-pay-03-lankaqr-contract.py

cd services/station-service
./mvnw -Dtest=LankaQrServiceTests,LankaQrGraphQlControllerTests,LankaQrMigrationTests test

cd apps/operator-web
node --test tests/lankaqr-policy.test.mjs
```

## Coordination

- Preferred next was OPS-07 spare-parts — no catalogue OPS-07 / no verification cell; fell through to PAY-03 (not tip-covered).
- Skips ENR-02 (Worker B) and AUTH-02 (Worker C).
- Avoids open residual PRs including `#372`.
- VG-209 owner-signed freeze attestation remains OPEN for human owner (not claimed here).

## Explicit non-claims

- Live bank/acquirer LANKAQR capture
- Closure of #49 / #64
- Owner-signed freeze attestation (VG-209)
- `CommercialActivationGate` (remains unwired; gates DISABLED)
