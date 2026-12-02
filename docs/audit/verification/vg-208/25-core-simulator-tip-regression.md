# VG-208 — Core live-WS + scheduled drain tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen [#10](https://github.com/Suthankan1/voltgrid/issues/10)).

Software-evidence tip pack after the GraphQL/residual wave. Re-verifies representative VG-208 live-WS and dual-context scheduled-dispatch cells already on `main` and adds a static Mac gate so those contracts cannot silently regress. Numbered **25** because open `#416` reserves `24-…` for mid-session credential revoke.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `91c611dbfb5805f097c0a69d628ab0a10a79fe8a` (includes coordinator tip `2a6ff8f3` / `#421`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Auth revoke + late Accepted ignore | Live WS before CALL / terminal ignore | `OcppWebSocketSimulatorAuth01RevocationIntegrationTests` (`20-…`) |
| Accepted ≠ charging → OBSERVED | Matching Started/Ended TransactionEvent | `OcppWebSocketSimulatorObservedLifecycleIntegrationTests` (`17-…`) |
| Malformed / oversize / FormatViolation | Session close vs keep-open | `OcppWebSocketSimulatorMalformedOversizeIntegrationTests` (`18-…`) |
| Scheduled dual-context drain | Real `StationCommandDispatchScheduler` | `DualContextStationCommandDispatchScheduledDrainIntegrationTests` (`19-…`) |
| Survivor drain after peer death | Surviving scheduler only | `DualContextStationCommandDispatchScheduledPeerDeathIntegrationTests` (`21-…`) |
| PENDING late Accepted | Accepted while PENDING; late ignore | `OcppWebSocketSimulatorPendingLateAcceptedIntegrationTests` (`23-…`) |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=OcppWebSocketSimulatorAuth01RevocationIntegrationTests,OcppWebSocketSimulatorObservedLifecycleIntegrationTests,OcppWebSocketSimulatorMalformedOversizeIntegrationTests,DualContextStationCommandDispatchScheduledDrainIntegrationTests,DualContextStationCommandDispatchScheduledPeerDeathIntegrationTests,OcppWebSocketSimulatorPendingLateAcceptedIntegrationTests test

python3 tests/infrastructure/verify-vg208-simulator-contract.py
```

Local re-verify on author tip: PeerDeath IT 1/0/0 and PendingLateAccepted IT 4/0/0 green; Mac gate OK.

## Not claimed

- Physical charger / RFID-on-hardware acceptance
- Mid-session station credential revoke live-WS IT (open `#416` / reserved `24-…`)
- Shared Redis/DB OCPP session registry
- Exactly-once wire delivery
- Closure of #10 / #64
- Freeze attestation
