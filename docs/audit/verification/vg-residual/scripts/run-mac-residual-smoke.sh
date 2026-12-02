#!/usr/bin/env bash
# Mac residual smoke pack for VG dual-context + VG-207 + Terraform plan-only.
# Docs-only companion: ../06-mac-dual-context-and-terraform-smoke.md
# No apply, no live AWS, no GraphQL schema edits, gates stay DISABLED.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../../../.." && pwd)"
cd "$ROOT"
TIP="$(git rev-parse HEAD)"
echo "run-mac-residual-smoke: tip=${TIP}"

echo "== Ops dual-context membership revoke =="
(
  cd services/operations-service
  ./mvnw -Dtest=DualContextOperationsMembershipRevocationIntegrationTests test
)

echo "== Station dual-context membership revoke =="
(
  cd services/station-service
  ./mvnw -Dtest=DualContextMembershipRevocationIntegrationTests test
)

echo "== VG-207 trace + correlation smoke =="
(
  cd services/station-service
  ./mvnw -Dtest=StationStatusOutboxWriterTracePropagationTests,ObservabilityCorrelationPatternSmokeTests test
)

echo "== Terraform plan-only (no apply) =="
./infrastructure/terraform/environments/dev/scripts/verify-plan-only.sh

echo "run-mac-residual-smoke: OK (tip=${TIP})"
