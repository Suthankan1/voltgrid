# PAY-03 LANKAQR foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#49](https://github.com/Suthankan1/voltgrid/issues/49).

## Scope

1. Flyway `V54__lankaqr_foundation.sql` — sandbox QR intents; live_capture_authorized=false.
2. `LankaQrService` — create/expire sandbox intents; no live acquirer calls.
3. `LankaQrCaptureMode.DISABLED`.
4. Operator-web `lankaqr-policy` mirrors the gate.

Real payments / partner / OCPI / `CommercialActivationGate` stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=LankaQrServiceTests,LankaQrMigrationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/lankaqr-policy.test.mjs
# pass
```

## Not claimed

- Bank/acquirer integration
- Closure of #49
