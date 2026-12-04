# X-DOC-001 root README reconciliation

Evidence for [X-DOC-001 #557](https://github.com/Suthankan1/voltgrid/issues/557). Baseline tip before edit: Batch 004 / 09 mark-verified `bdfcc5159688235c0e3a952c5f96a1879f671d1a`.

## Trace to source

| README area | Source checked | Disposition |
| --- | --- | --- |
| Product scope (backend + Operator/Driver web + sessions) | `services/*`, `apps/operator-web`, `apps/driver-web`, `apps/shared-auth`, ADR 0018 | Intro and Current Status updated; no production-readiness claim |
| Root Compose | `compose.yaml` (+ postgres include) | Documented as backend-only; OIDC remains a prerequisite |
| Backend architecture diagram | Station / Authorization / Operations ownership | Kept; labeled as backend path |
| CI/CD | `.github/workflows/*.yml` (12 files) + release-candidate scope | Replaced "three backend services only" with accurate inventory |
| Prometheus / Jaeger | README Observability + `observability/` | Moved out of default stack claim; optional local images noted |
| Operator routes / gates G1/G3/G7 | `apps/operator-web/README.md`, existing README text | Preserved; human gates still pending |
| Driver gates | `apps/driver-web/README.md` | Added summary; live charge/payment remain gated |
| AWS history | existing README + Terraform path | Preserved as retired verified milestone |
| Release numbers | `docs/releases/v0.2.0.md`, prior README | Preserved; no new release assigned |

## Stale claims removed or corrected

1. "learning-focused backend engineering project" implied backend-only scope.
2. CI/CD claimed build/test for "all three backend services" only.
3. Current Status omitted Driver Web and shared browser-session helpers while detailing Operator.
4. Technology stack listed Prometheus/Jaeger without the existing note that the default root stack does not start them.
5. Irregular leading spaces on Current Status bullets.

## Unsupported claims avoided

No claim that production shared BFF restore (#520 / B-SESSION), hosted fork isolation (#535 / B-FORK), live charger commands, licensed payments, or human Gates G1/G3/G7 are complete.

## Local checks

```text
python3 docs/development/completion/validate_tracker.py
git diff --check
```

## Tested candidate

Evidence commit: `1c7080566fabd960d5a617073ef98a59329b0093` · PR #1167.

## Hosted CI note

Full release-candidate run [47268661245](https://github.com/Suthankan1/voltgrid/actions/runs/47268661245) on tip `88f155fa` reached near-completion (backend, image-scan, restore, browser-sessions, most Operator suites green) then was cancelled by `cursor[bot]` while `driver / test` was still running. Aggregate correctly failed. This commit re-triggers the same tip tree verification.

Hosted full release success: [run 47271203015](https://github.com/Suthankan1/voltgrid/actions/runs/47271203015) on tip `8006f421`. Codex clean on that tip.

Post-merge-sync full release success: [run 47272996796](https://github.com/Suthankan1/voltgrid/actions/runs/47272996796) on tip `98134d6c`.
