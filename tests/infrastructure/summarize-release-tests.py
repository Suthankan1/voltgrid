"""Save Surefire/Failsafe suite counts without copying report properties or process logs."""
import json
import os
import sys
from pathlib import Path
from xml.etree import ElementTree

module = Path(sys.argv[1])
suites = []
for directory in ("surefire-reports", "failsafe-reports"):
    for report in sorted((module / "target" / directory).glob("TEST-*.xml")):
        root = ElementTree.parse(report).getroot()
        suites.append({
            "name": root.attrib["name"],
            **{key: int(root.attrib.get(key, 0)) for key in ("tests", "errors", "failures", "skipped")},
        })
if not suites or not sum(s["tests"] for s in suites):
    sys.exit(f"No test results found in {module}")
totals = {key: sum(s[key] for s in suites) for key in ("tests", "errors", "failures", "skipped")}
totals["passed"] = totals["tests"] - totals["errors"] - totals["failures"] - totals["skipped"]
result = {"sha": os.environ["GITHUB_SHA"], "totals": totals, "suites": suites}
Path(sys.argv[2]).write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
print(json.dumps(totals))
