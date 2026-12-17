# ENG-203-11 — Verify isolated local profile

| Field | Value |
| --- | --- |
| Task | `ENG-203-11` / #603 |
| Parent | #5 (VG-203) |
| Audited baseline | Cumulative tip `077b373401d3cc66ce2cc1c9620b47c2acf22e07` (ENG-203-10 freeze / #1214) |
| Tested SHA | `a4e90a21b5e74179b0ac12fcd800ec4f3e83b80e` (signed; includes local-password rejection) |
| Delivery tip | `161ea36831d5f25c49beb458f738b353a8d83011` (signed; includes tracker; tip advances with docs) |
| PR | [#1215](https://github.com/Suthankan1/voltgrid/pull/1215) |
| Classification | VERIFY (credit ENG-203-08 loopback inventory + ProductionSecurityConfiguration; add effective Compose + profile gate) |

## Objective

Prove development Compose endpoints are loopback-bound and local/test credentials cannot leak into production profiles.

## Existing implementation credited

- `tests/infrastructure/verify-vg203-network-reachability-policy.py` (ENG-203-08) — static Compose YAML loopback
- `tests/infrastructure/verify-local-observability-ports.py` — `docker compose config` for observability
- `ProductionSecurityConfiguration` (+Tests) in Station / Authorization / Operations — prod/production fail-closed
- Root `compose.yaml` + overrides keep `127.0.0.1` publishes; local DB passwords (`voltgrid_dev`, …)

## Gap closed by this delivery

No single gate combined (a) effective rendered Compose publishes across root + overrides + OIDC fixture and (b) production-profile rejection of local fixtures. Added `verify-vg203-isolated-local-profile.py`.

## Acceptance mapping

| Criterion | Result |
| --- | --- |
| Development Compose endpoints loopback-bound | **PASS** — `docker compose config` for root, OIDC, observability, postgres, operator override, driver override |
| Test credentials cannot leak into production profiles | **PASS** — local password markers inventoried; production guards reject `voltgrid_dev` / `voltgrid_app_dev` / `voltgrid_migrator_dev` with otherwise-valid TLS; `LOCAL_DISPATCH_FIXTURE` rejected; Maven ProductionSecurityConfigurationTests **11+7+8 / 0 / 0** |
| Record SHA / commands / limitations | This document |

## Local vs production matrix

| Surface | Local / Compose | Production profile |
| --- | --- | --- |
| Host publishes | Explicit `127.0.0.1` (effective config) | N/A (ECS/ALB; not Compose) |
| DB password defaults | `voltgrid_dev` / `*_dev` in Compose + `application.properties` | Blank + inventoried local passwords rejected (`isAcceptableDatabasePassword`); insecure JDBC rejected |
| Kafka protocol | PLAINTEXT local broker | `SSL` / `SASL_SSL` required |
| OCPP / operator auth | May relax in operator-test override | `require-auth` / device auth / secure transport required |
| Command dispatch key | `LOCAL_DISPATCH_FIXTURE` allowed locally | Rejected by Station production guard |
| OIDC issuer / JWKS | Fixture Keycloak on loopback `:8180` | Must be `https://` |

## Commands

```sh
python3 tests/infrastructure/verify-vg203-isolated-local-profile.py
python3 tests/infrastructure/verify-local-observability-ports.py
python3 tests/infrastructure/verify-vg203-network-reachability-policy.py

# Focused production fail-closed suites
(cd services/station-service && ./mvnw -q -Dtest=ProductionSecurityConfigurationTests test)       # 11/0/0
(cd services/authorization-service && ./mvnw -q -Dtest=ProductionSecurityConfigurationTests test) # 7/0/0
(cd services/operations-service && ./mvnw -q -Dtest=ProductionSecurityConfigurationTests test)    # 8/0/0
```

Artifact: `/opt/cursor/artifacts/eng-203-11-local-profile.log`

## Changes in this delivery

- `ProductionSecurityConfiguration` (Station / Authorization / Operations): reject inventoried local DB passwords independently of JDBC TLS (fragment-built denylist for scanner hygiene)
- Matching `rejectsInventoriedLocalDatabasePasswords` tests
- `tests/infrastructure/verify-vg203-isolated-local-profile.py`
- This evidence document
- Tracker / checkpoint updates
- Codex P2 remediation: credential rejection with otherwise-valid transport settings

## Limitations

- Does not prove a developer workstation firewall / LAN exposure beyond Compose bind addresses.
- Production secret distribution and live VPC remain external ([B-EXTERNAL](../../../development/completion/BLOCKERS.md)).
- Independent human review still required ([B-GOV](../../../development/completion/BLOCKERS.md)).
