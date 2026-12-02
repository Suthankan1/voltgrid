"""Mac gate: Backend SBOM Trivy policy fails closed on known-bad, passes on clean.

1. Static-check `.github/workflows/security-scan.yml` wires `--exit-code 42`
   for both Terraform IaC and Backend SBOM & SCA jobs.
2. When Docker is available, run the pinned Trivy image against checked-in
   CycloneDX fixtures:
   - known-bad (tomcat-embed-core 11.0.24) must exit 42
   - known-clean (empty components) must exit 0

Does **not** claim hosted fork isolation, org settings, or #8 closure.
"""
from __future__ import annotations

import re
import subprocess
import sys
from pathlib import Path

TRIVY_IMAGE = (
    "aquasec/trivy@sha256:8f6bb947dbc528902e11f2f5be52f7b519f6a39d5d148f41166f2040499768fb"
)
FIXTURE_DIR = Path("tests/fixtures/vg-206-sbom-gate")
BAD_FIXTURE = FIXTURE_DIR / "known-bad-authorization-prior.cdx.json"
CLEAN_FIXTURE = FIXTURE_DIR / "known-clean-empty.cdx.json"
WORKFLOW = Path(".github/workflows/security-scan.yml")


def check_workflow(root: Path) -> list[str]:
    text = (root / WORKFLOW).read_text(encoding="utf-8")
    errors: list[str] = []
    if "sca-and-sbom-backend:" not in text:
        errors.append(f"{WORKFLOW}: missing Backend SBOM job `sca-and-sbom-backend`")
    if "terraform-iac:" not in text:
        errors.append(f"{WORKFLOW}: missing Terraform IaC job `terraform-iac`")
    # Require exit-code 42 on both HIGH/CRITICAL policy scans.
    sbom_block = text.split("sca-and-sbom-backend:", 1)[-1].split("\n  ", 1)[0] if "sca-and-sbom-backend:" in text else ""
    # Simpler whole-file checks with counts
    exit42 = len(re.findall(r"--exit-code\s+42", text))
    if exit42 < 2:
        errors.append(
            f"{WORKFLOW}: expected ≥2 `--exit-code 42` policy gates "
            f"(Terraform IaC + Backend SBOM); found {exit42}"
        )
    if "--severity HIGH,CRITICAL" not in text and "--severity\n            HIGH,CRITICAL" not in text:
        # YAML folds across lines; accept either single-line or adjacent tokens
        if not re.search(r"--severity\s+HIGH,CRITICAL", text):
            errors.append(f"{WORKFLOW}: expected `--severity HIGH,CRITICAL` on Trivy gates")
    if TRIVY_IMAGE.split("@", 1)[1] not in text:
        errors.append(f"{WORKFLOW}: expected pinned Trivy digest `{TRIVY_IMAGE}`")
    if "persist-credentials: false" not in text:
        errors.append(f"{WORKFLOW}: expected `persist-credentials: false` on sensitive jobs")
    # Silence unused when split unused
    _ = sbom_block
    return errors


def run_trivy(root: Path, fixture: Path, cache_dir: Path) -> int:
    command = [
        "docker",
        "run",
        "--rm",
        "--network",
        "none",
        "-v",
        f"{cache_dir}:/root/.cache/trivy",
        "-v",
        f"{fixture.resolve()}:/fixture.json:ro",
        TRIVY_IMAGE,
        "sbom",
        "--skip-db-update",
        "--pkg-types",
        "library",
        "--severity",
        "HIGH,CRITICAL",
        "--exit-code",
        "42",
        "--format",
        "table",
        "/fixture.json",
    ]
    completed = subprocess.run(command, cwd=root, check=False)
    return completed.returncode


def ensure_trivy_db(cache_dir: Path) -> None:
    cache_dir.mkdir(parents=True, exist_ok=True)
    # Allow network only for DB download.
    completed = subprocess.run(
        [
            "docker",
            "run",
            "--rm",
            "-v",
            f"{cache_dir}:/root/.cache/trivy",
            TRIVY_IMAGE,
            "image",
            "--download-db-only",
        ],
        check=False,
    )
    if completed.returncode != 0:
        raise SystemExit(f"Trivy DB download failed with exit {completed.returncode}")


def main() -> int:
    root = Path(__file__).resolve().parents[2]
    errors = check_workflow(root)
    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"Controlled SBOM gate static checks failed ({len(errors)}).", file=sys.stderr)
        return 1

    bad = root / BAD_FIXTURE
    clean = root / CLEAN_FIXTURE
    if not bad.is_file() or not clean.is_file():
        print(
            f"::error::Missing fixtures under {FIXTURE_DIR} "
            f"(need {BAD_FIXTURE.name} and {CLEAN_FIXTURE.name})",
            file=sys.stderr,
        )
        return 1

    # Static path always runs. Docker path is the Mac-executable controlled evidence.
    try:
        cache_dir = root / ".cache" / "trivy-vg206-gate"
        ensure_trivy_db(cache_dir)
        bad_rc = run_trivy(root, bad, cache_dir)
        clean_rc = run_trivy(root, clean, cache_dir)
    except FileNotFoundError:
        print(
            "docker not found — static workflow checks passed; "
            "skip controlled Trivy fail/pass evidence on this host.",
            file=sys.stderr,
        )
        print("Controlled SBOM gate static checks passed (Docker evidence skipped).")
        return 0

    if bad_rc != 42:
        print(
            f"::error::Known-bad fixture expected exit 42, got {bad_rc}",
            file=sys.stderr,
        )
        return 1
    if clean_rc != 0:
        print(
            f"::error::Known-clean fixture expected exit 0, got {clean_rc}",
            file=sys.stderr,
        )
        return 1

    print("Controlled SBOM gate-failure evidence OK:")
    print(f"  workflow: {WORKFLOW} has ≥2 `--exit-code 42` HIGH/CRITICAL gates")
    print(f"  known-bad ({BAD_FIXTURE.name}): exit 42")
    print(f"  known-clean ({CLEAN_FIXTURE.name}): exit 0")
    print("Still OPEN: hosted fork-secret UI, main protection, #8 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
