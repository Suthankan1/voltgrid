# DRV-01 driverShellStatus UI wire

Dated 2026-12-02 (Asia/Colombo). Residual driver-shell acceptance for [#30](https://github.com/Suthankan1/voltgrid/issues/30) (Refs only; do not reopen). Programme tracking Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

Wires the landed Station GraphQL product surface `driverShellStatus` (`#294`) into `apps/driver-web` as a fail-closed presentation policy + optional fetch helper. Does **not** enable live remote start/stop, licensed payments/maps, offline financial cache, or charger-local offline auth.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `66953a33` (`#307` on `main`) |

## What landed

| Change | Path | Purpose |
| --- | --- | --- |
| Fail-closed policy | `apps/driver-web/src/lib/driver-shell-status-policy.ts` | Validate/interpret `DriverShellStatus`; refuse enablement claims |
| Fetch helper | `apps/driver-web/src/lib/driver-shell-status-api.ts` | Query `driverShellStatus(organizationId)`; missing org/endpoint → DISABLED snapshot |
| Journey composition | `apps/driver-web/src/lib/driver-journey-composition.ts` | New `shell` step gated on interpreted status |
| Tests | `apps/driver-web/tests/driver-shell-status-policy.test.mjs` (+ journey update) | Policy + fail-closed API without live Station |

## Automated evidence

```bash
cd apps/driver-web
node --test tests/driver-shell-status-policy.test.mjs tests/driver-journey-composition.test.mjs
```

## Disposition

| Item | Disposition | Owner |
| --- | --- | --- |
| `driverShellStatus` fail-closed client wire (this dossier) | `FIXED` (policy + static tests) | Driver / frontend |
| Full Next.js driver discover chrome (App Router shell) | See [05-driver-pwa-next-chrome.md](05-driver-pwa-next-chrome.md) | Frontend |
| Full Next.js driver OIDC sign-in | `OPEN` | Frontend follow-on |
| Live remote start/stop / licensed payments / map tiles | DISABLED | Product + counsel |
| Closure of [#30](https://github.com/Suthankan1/voltgrid/issues/30) | Not claimed | — |

## Coordination

- Avoids `#308` OPS-01 operator remote-command capability UI (`apps/operator-web/**`, `ops-01/**`).
- Does not touch `station.graphqls`, observability, VG-205 restore drill, or IdP egress terraform.
- GraphQL product gates remain **DISABLED**.

## Explicit non-claims

- Closure of #30 / #64
- Enabling any `DriverFeatureGates` live capability
- Production driver OIDC session or Station GraphQL auth cutover
- OPS-01 extended remote commands / CommercialActivationGate
