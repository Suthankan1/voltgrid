"""Mac gate: VG-206 Terraform/IaC disposition tip contract.

Static checks only — does not run Docker Trivy or claim AWS apply.
"""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED_DISPOSITION_NEEDLES = (
    "AWS-0054",
    "AWS-0030",
    "AVD-AWS-0053",
    "AVD-AWS-0104",
    "0.0.0.0/0",
    "ACCEPTED_RESIDUAL",
    "FIXED",
    "idp_https_egress",
)


def main() -> int:
    root = Path(__file__).resolve().parents[2]
    errors: list[str] = []

    lb = root / "infrastructure/terraform/environments/dev/load-balancer.tf"
    security = root / "infrastructure/terraform/environments/dev/security.tf"
    variables = root / "infrastructure/terraform/environments/dev/variables.tf"
    locals_tf = root / "infrastructure/terraform/environments/dev/locals.tf"
    workflow = root / ".github/workflows/security-scan.yml"
    register = root / "docs/audit/verification/vg-206/05-finding-disposition-register.md"
    dossier = root / "docs/audit/verification/vg-206/10-iac-finding-disposition-tip.md"
    trivy_gate = root / "tests/infrastructure/verify-trivy-iac-high-critical.py"

    for path in (lb, security, variables, locals_tf, workflow, register, dossier, trivy_gate):
        if not path.is_file():
            errors.append(f"missing required file: {path.relative_to(root)}")

    if lb.is_file() and "#trivy:ignore:AVD-AWS-0053" not in lb.read_text(encoding="utf-8"):
        errors.append("load-balancer.tf: missing #trivy:ignore:AVD-AWS-0053")

    if security.is_file():
        text = security.read_text(encoding="utf-8")
        if text.count("#trivy:ignore:AVD-AWS-0104") < 2:
            errors.append("security.tf: expected ≥2 #trivy:ignore:AVD-AWS-0104 annotations")
        if "idp_https_egress_cidrs" not in text:
            errors.append("security.tf: missing idp_https_egress_cidrs wiring")

    if variables.is_file() and "variable \"idp_https_egress_cidrs\"" not in variables.read_text(
        encoding="utf-8"
    ):
        errors.append("variables.tf: missing idp_https_egress_cidrs variable")

    if locals_tf.is_file() and "idp_https_prefix_list_enabled" not in locals_tf.read_text(
        encoding="utf-8"
    ):
        errors.append("locals.tf: missing idp_https_prefix_list_enabled")

    if workflow.is_file():
        wf = workflow.read_text(encoding="utf-8")
        if "terraform-iac" not in wf:
            errors.append("security-scan.yml: missing terraform-iac job")
        if "HIGH,CRITICAL" not in wf and "HIGH,CRITICAL" not in wf.replace(" ", ""):
            # tolerate YAML list form
            if "HIGH" not in wf or "CRITICAL" not in wf:
                errors.append("security-scan.yml: Trivy severity HIGH/CRITICAL not evident")

    if register.is_file():
        reg = register.read_text(encoding="utf-8")
        if "## Terraform / IaC (Trivy config)" not in reg:
            errors.append("05-…: missing Terraform / IaC section")
        for needle in REQUIRED_DISPOSITION_NEEDLES:
            if needle not in reg:
                errors.append(f"05-…: missing disposition needle {needle!r}")

    if dossier.is_file():
        tip = dossier.read_text(encoding="utf-8")
        for needle in (
            "AVD-AWS-0053",
            "AVD-AWS-0104",
            "verify-vg206-iac-disposition-contract.py",
            "07751620",
            "#329",
        ):
            if needle not in tip:
                errors.append(f"10-… dossier missing expected token: {needle}")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-206 IaC disposition contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("IaC disposition anchors present (ignores, IdP prefix-list wiring, CI job).")
    print("Disposition register Terraform/IaC rows still cited.")
    print("Still not claimed: AWS apply, production CIDRs, #8 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
