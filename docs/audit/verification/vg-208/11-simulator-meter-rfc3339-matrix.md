# VG-208 — Live OCPP simulator MeterValues RFC3339 / normalization

- **Refs**: [#10](https://github.com/Suthankan1/voltgrid/issues/10), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #10)
- **Base**: main after #191 (`2ca33be`); complements fixture `StationMeterValueIntegrationTests` and dossier 08 exclusions
- **Complements**: #192 live-WS auth/OOO matrix

## Coverage

| Cell | Evidence | Status |
| --- | --- | --- |
| MeterValues over live WS with `+05:30` RFC3339 offset → UTC sample | `meterValuesWithRfc3339OffsetNormalizeOverLiveWebSocket` | PASSED |
| kWh → Wh normalization on live WS path | same | PASSED |
| Duplicate MeterValues frames remain idempotent over live WS | `duplicateMeterValuesOverLiveWebSocketRemainIdempotent` | PASSED |

```bash
cd services/station-service
./mvnw -Dtest=OcppWebSocketSimulatorMeterValuesIntegrationTests test
# Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
```

## Not claimed

- Multi-process dispatch ownership / crash-window dual-context (still deferred).
- Physical hardware metering acceptance.
- Closure of #10 / #64.
