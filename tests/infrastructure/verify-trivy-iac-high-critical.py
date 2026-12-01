"""Fail when Terraform HIGH/CRITICAL misconfigurations remain after ignores."""
from __future__ import annotations

import subprocess
import sys
from pathlib import Path

TRIVY_IMAGE = (
    "aquasec/trivy@sha256:8f6bb947dbc528902e11f2f5be52f7b519f6a39d5d148f41166f2040499768fb"
)


def main() -> None:
    root = Path(__file__).resolve().parents[2]
    terraform_dir = root / "infrastructure" / "terraform" / "environments" / "dev"
    command = [
        "docker",
        "run",
        "--rm",
        "-v",
        f"{terraform_dir}:/terraform:ro",
        TRIVY_IMAGE,
        "config",
        "--severity",
        "HIGH,CRITICAL",
        "--exit-code",
        "42",
        "--format",
        "table",
        "/terraform",
    ]
    completed = subprocess.run(command, check=False)
    if completed.returncode not in (0, 42):
        raise SystemExit(f"Trivy failed unexpectedly with exit {completed.returncode}")
    if completed.returncode == 42:
        raise SystemExit("Terraform HIGH/CRITICAL misconfigurations remain")
    print("Terraform HIGH/CRITICAL Trivy config scan is clean for environments/dev.")


if __name__ == "__main__":
    try:
        main()
    except FileNotFoundError:
        raise SystemExit("docker is required for the Trivy IaC gate") from None
    sys.exit(0)
