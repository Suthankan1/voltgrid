#!/usr/bin/env bash
# Offline Terraform residual check for the development environment.
# No AWS credentials, backend, or apply — mock-provider tests only.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
terraform version
terraform fmt -check -recursive
terraform init -backend=false -input=false -lockfile=readonly
terraform validate
terraform test
echo "verify-plan-only: OK (fmt + validate + terraform test; no apply)"
