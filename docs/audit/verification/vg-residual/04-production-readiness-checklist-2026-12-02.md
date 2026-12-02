# Production-readiness checklist (Mac-local residual wave)

Dated 2026-12-02 (Asia/Colombo). Programme tracking Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

Does **not** close #4–#11 / #64, claim commercial readiness, waive VG-209 human/security gates, or enable live partner/OCPI/payments/`CommercialActivationGate`/hardware/V2G/PnC.

Main tip at authoring: `db91c5e8` (includes residual PRs `#296`–`#299` and GraphQL `#294`). Refresh after `#301`–`#303`: tip `6c8903be`. Later tip `66953a33` includes `#304`–`#307` + `#309` (`#308` frontend capability UI may still be open).

## Purpose

Single Mac-operator checklist after the residual docs/test wave (`#296` inventory, `#297` VG-206 disposition, `#298` VG-207 trace/redaction smoke, `#299` Terraform plan-only). Confirms Ops dual-context membership revoke remains a landed audit cell (do **not** re-land). Separates software-complete-on-main from externally blocked release gates.

## A — Landed software cells (do not re-implement)

| Cell | Evidence | Smoke |
| --- | --- | --- |
| Ops dual-context membership revoke | `vg-202/final-acceptance/15-operations-dual-context-membership-revoke.md` | `./mvnw -Dtest=DualContextOperationsMembershipRevocationIntegrationTests test` (operations-service) |
| Durable directory BFF session store | `vg-202/final-acceptance/14-durable-shared-bff-session-store.md` | See dossier |
| VG-206 Critical/High disposition register | `vg-206/05-finding-disposition-register.md` (`#297`) | Docs + tip CI run IDs |
| VG-207 outbox W3C trace + correlation smoke | `vg-207/04-trace-propagation-and-redaction-smoke.md` (`#298`) | `StationStatusOutboxWriterTracePropagationTests`, `ObservabilityCorrelationPatternSmokeTests` |
| Terraform plan-only + runtime role notes | `vg-residual/03-terraform-plan-only-and-runtime-roles.md` (`#299`) | `infrastructure/terraform/environments/dev/scripts/verify-plan-only.sh` |
| Residual inventory refresh | `vg-residual/02-…` (`#296`) | Docs |

## B — Mac-local regression checklist (before citing tip)

Run on a developer machine with Docker where Testcontainers apply. Record tip SHA + pass/fail.

```bash
TIP=$(git rev-parse HEAD)

# Ops dual-context revoke (VG-202)
cd services/operations-service
./mvnw -Dtest=DualContextOperationsMembershipRevocationIntegrationTests test

# VG-207 smoke (station)
cd ../station-service
./mvnw -Dtest=StationStatusOutboxWriterTracePropagationTests,ObservabilityCorrelationPatternSmokeTests test

# Terraform plan-only (no apply)
cd ../..
./infrastructure/terraform/environments/dev/scripts/verify-plan-only.sh
```

Optional broader residual smoke remains listed in `01-…` / `02-…`.  
Executed pass evidence for section B (plus Station dual-context): [06-mac-dual-context-and-terraform-smoke.md](06-mac-dual-context-and-terraform-smoke.md); wrapper [scripts/run-mac-residual-smoke.sh](scripts/run-mac-residual-smoke.sh).

## C — Still open on main (software-adjacent, not frontend)

| Item | Notes | Owner posture |
| --- | --- | --- |
| Local alert notification delivery (AM intake) | `vg-207/09-…` + `verify-alert-notification-delivery.py`; production page still OPEN | Observability / platform |
| Hosted fork-isolation / release provenance | YAML hygiene `06-…` + posture `08-…` (`verify-release-provenance-posture.py`); main branch protection / SLSA still `OPEN` | Security / release engineer |
| Controlled SBOM gate-failure evidence | `vg-206/09-…` + `verify-controlled-sbom-gate-failure.py` (known-bad exit 42 / clean exit 0) | Security / platform |
| IdP HTTPS egress prefix-list (Trivy `ACCEPTED_RESIDUAL`) | Wiring in `vg-206/07-…` + `idp_https_egress_cidrs`; supply real CIDRs before freeze | Infra |
| Owner/counsel data-retention purge policy | Engineering posture in `vg-205/11-…`; schedule/PDPA still `OPEN` | Owner + counsel |
| GraphQL product surfaces | Drain complete through `#295`; keep gates **DISABLED** | Merge lead |
| Frontend real journeys | Operator/driver UX over landed GraphQL — **Worker C / frontend lane** | Do not collide from this residual lane |

## D — Externally blocked (VG-209 / #11)

| Gate | Status |
| --- | --- |
| Independent penetration test | **BLOCKED** |
| Bounded 5k-station load / recovery | **BLOCKED** |
| Owner G1–G8 / a11y / usability | **BLOCKED** |
| Commercial / public environment “READY” | **NOT READY** |

See [vg-209/01-release-readiness-snapshot.md](../vg-209/01-release-readiness-snapshot.md).

## E — Explicit non-claims

- Closure of milestone issues #4–#11 or programme #64
- Live AWS apply, paid registry push, pen-test fabrication
- Enablement of live commercial/OCPI/partner/PnC/V2G/LANKAQR capture
- Re-implementation of Ops dual-context revoke or VG-208 simulator matrices already on main
