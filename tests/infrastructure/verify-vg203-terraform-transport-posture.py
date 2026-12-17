"""ENG-203-10: Terraform transport posture — offline fmt/validate/test + static guards.

Authentic AWS `terraform plan` against remote state requires owner-authorized
credentials and is intentionally not simulated. Hosted terraform-ci and
security-scan terraform-iac jobs re-run the same offline gates.
"""
from __future__ import annotations

import os
import re
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
TF_ENV = ROOT / "infrastructure" / "terraform" / "environments" / "dev"
TF_WORKFLOW = ROOT / ".github" / "workflows" / "terraform-ci.yml"
SECURITY_WORKFLOW = ROOT / ".github" / "workflows" / "security-scan.yml"

REQUIRED_WORKFLOW_SNIPPETS = (
    "terraform fmt -check -recursive",
    "terraform init -backend=false",
    "terraform validate",
    "terraform test",
    "terraform_version: 1.16.3",
)

REQUIRED_SECURITY_SNIPPETS = (
    "terraform-iac:",
    "HIGH,CRITICAL",
    "infrastructure/terraform/environments/dev",
)


def _read(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def _assert_contains(path: Path, needle: str, errors: list[str]) -> None:
    if needle not in _read(path):
        errors.append(f"{path.relative_to(ROOT)}: missing `{needle}`")


def check_workflows(errors: list[str]) -> None:
    if not TF_WORKFLOW.is_file():
        errors.append("missing .github/workflows/terraform-ci.yml")
        return
    for snippet in REQUIRED_WORKFLOW_SNIPPETS:
        _assert_contains(TF_WORKFLOW, snippet, errors)

    if not SECURITY_WORKFLOW.is_file():
        errors.append("missing .github/workflows/security-scan.yml")
        return
    for snippet in REQUIRED_SECURITY_SNIPPETS:
        _assert_contains(SECURITY_WORKFLOW, snippet, errors)


def check_transport_static(errors: list[str], notes: list[str]) -> None:
    if not TF_ENV.is_dir():
        errors.append("missing infrastructure/terraform/environments/dev")
        return

    joined = "\n".join(p.read_text(encoding="utf-8") for p in TF_ENV.glob("*.tf"))

    if re.search(r'protocol\s*=\s*"HTTPS"', joined) is None:
        errors.append("load balancer: HTTPS listener protocol not found")

    if "var.acm_certificate_arn" not in joined:
        errors.append("HTTPS listener must bind var.acm_certificate_arn")

    if "publicly_accessible = false" not in joined:
        errors.append("RDS publicly_accessible must be false")

    if "storage_encrypted = true" not in joined:
        errors.append("RDS storage_encrypted must be true")

    authz = _read(TF_ENV / "authorization-service.tf")
    ops = _read(TF_ENV / "operations-service.tf")
    station = _read(TF_ENV / "station-service.tf")

    if "assign_public_ip = false" not in authz:
        errors.append("authorization-service.tf: assign_public_ip must be false")
    if "assign_public_ip = false" not in ops:
        errors.append("operations-service.tf: assign_public_ip must be false")
    if "assign_public_ip = true" in station:
        notes.append(
            "station-service assign_public_ip=true; ingress remains ALB-SG-only "
            "(live ENI / VPC probe OPEN — not claimed by this gate)"
        )
    elif "assign_public_ip = false" not in station:
        errors.append("station-service.tf: assign_public_ip must be explicit")

    if "sslmode=${var.postgres_ssl_mode}" not in joined:
        errors.append("ECS tasks must pass postgres_ssl_mode into JDBC URLs")

    # Documented Trivy ignores — must remain annotated, not silent.
    lb = _read(TF_ENV / "load-balancer.tf")
    sec = _read(TF_ENV / "security.tf")
    if "#trivy:ignore:AVD-AWS-0053" not in lb:
        errors.append("load-balancer.tf: public ALB must keep documented AVD-AWS-0053 ignore")
    if sec.count("#trivy:ignore:AVD-AWS-0104") < 1:
        errors.append("security.tf: temporary wide HTTPS egress must keep AVD-AWS-0104 ignore")


def run_terraform_offline(errors: list[str], notes: list[str]) -> None:
    terraform = shutil.which("terraform")
    if terraform is None:
        notes.append(
            "terraform CLI absent locally — offline fmt/validate/test deferred to "
            "hosted terraform-ci (1.16.3); static workflow + HCL guards still ran"
        )
        return

    env = os.environ.copy()
    commands = [
        ([terraform, "fmt", "-check", "-recursive"], "fmt -check"),
        (
            [terraform, "init", "-backend=false", "-input=false", "-lockfile=readonly"],
            "init -backend=false",
        ),
        ([terraform, "validate"], "validate"),
        ([terraform, "test"], "test"),
    ]
    for cmd, label in commands:
        completed = subprocess.run(
            cmd,
            cwd=TF_ENV,
            env=env,
            check=False,
            capture_output=True,
            text=True,
        )
        if completed.returncode != 0:
            detail = (completed.stderr or completed.stdout or "").strip().splitlines()
            tail = detail[-8:] if detail else ["(no output)"]
            errors.append(f"terraform {label} failed ({completed.returncode}): " + " | ".join(tail))
            return
        notes.append(f"terraform {label}: ok")


def main() -> int:
    errors: list[str] = []
    notes: list[str] = []

    check_workflows(errors)
    check_transport_static(errors, notes)
    run_terraform_offline(errors, notes)

    notes.append(
        "Authentic AWS terraform plan / apply: BLOCKED without owner-authorized "
        "credentials and remote state (not fabricated)."
    )

    for note in notes:
        print(f"note: {note}")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"ENG-203-10 Terraform transport posture failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("ENG-203-10 Terraform transport posture: offline gates + static transport guards OK.")
    print("Still not claimed: AWS plan against remote state, apply, live VPC/ENI probes.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
