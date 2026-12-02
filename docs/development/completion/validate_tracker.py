"""Validate tracker integrity and print live counts (Python standard library)."""
import csv
import re
from collections import Counter
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
PROGRAMME = ROOT / "docs/programme/recovery-2026-12-02"
AUDIT = ROOT / "docs/audit/current-head"
STATES = {"NOT_STARTED", "READY", "IN_PROGRESS", "BLOCKED", "IMPLEMENTED",
          "TESTING", "VERIFIED", "PR_OPEN", "MERGED", "ACCEPTED",
          "SUPERSEDED", "DISPROVEN"}
DISPOSITIONS = {"VERIFY", "IMPLEMENT", "ALREADY_VERIFIED", "SUPERSEDED",
                "DISPROVEN", "SPLIT", "BLOCKED_EXTERNAL", "BLOCKED_ENVIRONMENT"}
PATTERN = re.compile(
    r"^(?:\| (ENG-\d+-\d+|X-[A-Z]+-\d+|AUD-NEW-\d+) \|"
    r"|- \[ \] \*\*([A-Z-]+\d+-\d+) —|- (CI-\d+):)"
)

def read_csv(path):
    with path.open(encoding="utf-8", newline="") as file:
        return list(csv.DictReader(file))

def source_ids():
    paths = sorted(PROGRAMME.glob("0[5-9]-*.md"))
    paths += [PROGRAMME / "10-cross-cutting-engineering-tasks.md",
              PROGRAMME / "03-ci-and-merge-governance.md",
              AUDIT / "11-refined-microtask-backlog.md"]
    ids = set()
    for path in paths:
        for line in path.read_text(encoding="utf-8").splitlines():
            match = PATTERN.match(line)
            if match:
                ids.add(next(v for v in match.groups() if v))
    ids.update(row["task_id"] for row in read_csv(AUDIT / "11-refined-microtask-backlog.csv"))
    return ids

def main():
    rows = read_csv(HERE / "TASKS.csv")
    counts = Counter(row["task_id"] for row in rows)
    errors = [f"duplicate ID: {key}" for key, count in counts.items() if count > 1]
    errors += [f"missing source ID: {key}" for key in sorted(source_ids() - counts.keys())]
    by_id = {row["task_id"]: row for row in rows}
    edges = {}
    for key, row in by_id.items():
        if not all(row.get(field, "").strip() for field in
                   ("task_id", "title", "description", "acceptance", "source", "issue")):
            errors.append(f"{key}: missing required field")
        if row["status"] not in STATES or row["disposition"] not in DISPOSITIONS:
            errors.append(f"{key}: invalid state or disposition")
        if row["status"] == "BLOCKED" and not row["blocker"].strip():
            errors.append(f"{key}: missing blocker")
        if row["status"] in {"VERIFIED", "MERGED", "ACCEPTED"} or row["disposition"] == "ALREADY_VERIFIED":
            if not re.fullmatch(r"[0-9a-f]{40}", row["verified_sha"]) or not row["test_evidence"].strip():
                errors.append(f"{key}: missing verification SHA or test evidence")
        if row["status"] in {"SUPERSEDED", "DISPROVEN"} and not row["test_evidence"].strip():
            errors.append(f"{key}: missing disposition evidence")
        if row["status"] in {"MERGED", "ACCEPTED"} and row["disposition"] == "IMPLEMENT":
            if not all(row[field].strip() for field in ("implementation_sha", "pr_url", "ci_url")):
                errors.append(f"{key}: missing implementation/PR/CI evidence")
        edges[key] = [d.strip() for d in row["dependencies"].split(";") if d.strip()]
        errors += [f"{key}: unknown dependency {d}" for d in edges[key] if d not in by_id]
    visiting, visited = set(), set()
    def visit(key):
        if key in visiting:
            errors.append(f"dependency cycle at {key}")
            return
        if key in visited or key not in edges:
            return
        visiting.add(key)
        for dep in edges[key]:
            visit(dep)
        visiting.remove(key)
        visited.add(key)
    for key in edges:
        visit(key)
    if sum(row["status"] in {"IN_PROGRESS", "IMPLEMENTED", "TESTING", "PR_OPEN"}
           for row in rows) > 1:
        errors.append("more than one active task")
    issues = read_csv(HERE / "ISSUE-ACCEPTANCE.csv")
    issue_counts = Counter(row["issue"] for row in issues)
    if set(issue_counts) != {f"#{n}" for n in range(3, 64)} or any(v != 1 for v in issue_counts.values()):
        errors.append("issue index must contain #3 through #63 exactly once")
    for row in issues:
        if row["acceptance_status"] == "ACCEPTED" and not row["evidence"].strip():
            errors.append(f"{row['issue']}: missing acceptance evidence")
    if errors:
        raise SystemExit("\n".join(errors))
    print(f"Validated {len(rows)} tasks; {len(issues)} issue rows.")
    for state, count in sorted(Counter(row["status"] for row in rows).items()):
        print(f"{state}: {count}")
    print("Dispositions:")
    for state, count in sorted(Counter(row["disposition"] for row in rows).items()):
        print(f"{state}: {count}")

if __name__ == "__main__":
    main()
