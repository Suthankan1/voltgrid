#!/usr/bin/env bash
# Mac release-freeze restore + replay drill (VG-205).
# Companion: ../12-release-freeze-restore-replay-drill.md
# Does not enable purge, touch IdP egress, or run live AWS restore.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../../../.." && pwd)"
cd "$ROOT"
TIP="$(git rev-parse HEAD)"
echo "run-release-freeze-restore-drill: tip=${TIP}"

echo "== Station restore + scheduled outbox replay boot =="
(
  cd services/station-service
  ./mvnw -Dtest=OutboxRestoreReplayBootIntegrationTests test
)

echo "== Station retention fail-closed / dry-run =="
(
  cd services/station-service
  ./mvnw -Dtest=StationDataRetentionSchedulerDisabledByDefaultTests,StationDataRetentionSchedulerIntegrationTests test
)

echo "== Operations retention fail-closed / dry-run =="
(
  cd services/operations-service
  ./mvnw -Dtest=OperationsDataRetentionSchedulerDisabledByDefaultTests,OperationsDataRetentionSchedulerIntegrationTests test
)

echo "run-release-freeze-restore-drill: OK (tip=${TIP})"
echo "Optional offline dump/restore lab: ./integration-tests/postgresql-restore/run.sh"
