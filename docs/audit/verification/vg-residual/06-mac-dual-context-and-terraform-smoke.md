# Mac residual smoke — dual-context + VG-207 + Terraform (executed)

- **Refs**: [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (non-closing; do not reopen #4–#11)
- **Main tip at evidence**: `70930fee` (`70930fee53128b6b96a0f58b92c79aab5a9d0a35`) — includes residual `#296`–`#300` and GraphQL drain through `#295`
- **When**: 2026-12-02 10:01–10:03 Asia/Colombo (2026-12-02T04:31Z–04:33Z UTC)
- **Machine**: local Mac — OpenJDK **25.0.4.1**, Terraform **1.16.3** (`darwin_arm64`), Testcontainers where applicable

Companion checklist (commands / posture): [04-production-readiness-checklist-2026-12-02.md](04-production-readiness-checklist-2026-12-02.md).  
Repeatable wrapper: [scripts/run-mac-residual-smoke.sh](scripts/run-mac-residual-smoke.sh).

## Scope

Record **executed** Mac-local pass evidence for:

1. Ops dual-context membership revoke (boolean 204/403 — no role downgrade path)
2. Station dual-context membership revoke (revoke + role-downgrade cells)
3. VG-207 outbox W3C trace propagation + observability correlation smoke
4. Terraform offline plan-only (`fmt` / `validate` / `test`; **no** apply)

Does **not** re-implement those cells. Frontend / operator–driver UI journeys stay in the Worker C lane. GraphQL product surfaces remain gates-DISABLED.

## Results

| Cell | Command | Result |
| --- | --- | --- |
| Ops dual-context revoke | `services/operations-service` → `./mvnw -Dtest=DualContextOperationsMembershipRevocationIntegrationTests test` | **Pass** — Tests run: **2**, Failures: **0**, Errors: **0**, Skipped: **0** (~18.9 s) |
| Station dual-context revoke | `services/station-service` → `./mvnw -Dtest=DualContextMembershipRevocationIntegrationTests test` | **Pass** — Tests run: **2**, Failures: **0**, Errors: **0**, Skipped: **0** (~13.8 s) |
| VG-207 outbox trace | `StationStatusOutboxWriterTracePropagationTests` | **Pass** — Tests run: **2**, Failures: **0**, Errors: **0**, Skipped: **0** (~0.8 s) |
| VG-207 correlation | `ObservabilityCorrelationPatternSmokeTests` | **Pass** — Tests run: **1**, Failures: **0**, Errors: **0**, Skipped: **0** (~0.06 s) |
| Terraform plan-only | `./infrastructure/terraform/environments/dev/scripts/verify-plan-only.sh` | **Pass** — fmt + validate + `ingress_scanning.tftest.hcl` **3** runs |

Surefire artifacts (local, not committed):

- `services/operations-service/target/surefire-reports/TEST-com.voltgrid.operations.api.security.DualContextOperationsMembershipRevocationIntegrationTests.xml`
- `services/station-service/target/surefire-reports/TEST-com.voltgrid.station.api.security.DualContextMembershipRevocationIntegrationTests.xml`
- `services/station-service/target/surefire-reports/TEST-com.voltgrid.station.messaging.outbox.StationStatusOutboxWriterTracePropagationTests.xml`
- `services/station-service/target/surefire-reports/TEST-com.voltgrid.station.observability.ObservabilityCorrelationPatternSmokeTests.xml`

Terraform console trailer:

```text
tests/ingress_scanning.tftest.hcl... pass
Success! 3 passed, 0 failed.
verify-plan-only: OK (fmt + validate + terraform test; no apply)
```

Dual-context and VG-207 Surefire rows were collected on tip `db91c5e8` (same Java/test sources as `70930fee`; delta to tip is docs-only `#300`). Terraform verify was re-run after rebase onto `70930fee`.

## Related evidence (already on main)

| Topic | Pointer |
| --- | --- |
| Ops dual-context dossier | [vg-202/final-acceptance/15-operations-dual-context-membership-revoke.md](../vg-202/final-acceptance/15-operations-dual-context-membership-revoke.md) |
| VG-207 smoke dossier | [vg-207/04-trace-propagation-and-redaction-smoke.md](../vg-207/04-trace-propagation-and-redaction-smoke.md) (`#298`) |
| Terraform residual dossier | [03-terraform-plan-only-and-runtime-roles.md](03-terraform-plan-only-and-runtime-roles.md) (`#299`) |
| Readiness checklist | [04-production-readiness-checklist-2026-12-02.md](04-production-readiness-checklist-2026-12-02.md) (`#300`) |

## Coordination

- **Worker C / frontend lane**: operator/driver UX over landed GraphQL — do not collide from this PR.
- **Worker B**: VG-207 `#298` already merged; this pack only re-runs those smokes as regression evidence.
- **Merge lead**: squash-merge only; this worker does not merge.

## Not claimed

- Closure of #4–#11 / #64
- Commercial readiness or live activation enablement
- Live `terraform apply` / AWS cutover
- Pen-test / 5k load / G1–G8 human gates (VG-209)
- Re-implementation of dual-context revoke or VG-208 simulator matrices
