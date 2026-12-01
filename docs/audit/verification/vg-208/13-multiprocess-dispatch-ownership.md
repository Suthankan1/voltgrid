# VG-208 — Multi-process dispatch ownership

- **Refs**: [#10](https://github.com/Suthankan1/voltgrid/issues/10), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only
- **Closes residual from** [06-dispatch-claim-boundary.md](06-dispatch-claim-boundary.md): concurrent multi-process relay ownership

## Evidence

`DualContextStationCommandDispatchOwnershipIntegrationTests` boots two independent Spring contexts sharing Postgres:

| Cell | Assertion | Status |
| --- | --- | --- |
| Concurrent `recoverNext` | Exactly one context finishes; one wire send; command `PENDING` | PASSED |
| Active in-lease claim | Peer `recoverNext` returns false while owner holds send mid-flight | PASSED |

```bash
cd services/station-service
./mvnw -Dtest=DualContextStationCommandDispatchOwnershipIntegrationTests test
```

Claim fencing already lives in `StationCommandDispatchRelay.claim`; this dossier proves it across process boundaries (dual JVM Spring contexts), not a single `@SpringBootTest` handler pair.

## Not claimed

- Exactly-once wire delivery (at-least-once remains).
- Physical charger acceptance.
- Closure of #10 / #64.
