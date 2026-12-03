import os
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path


SCRIPT = Path(__file__).resolve().with_name("bootstrap-maven.sh")
CENTRAL_ARCHIVE = (
    "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/"
    "3.9.16/apache-maven-3.9.16-bin.zip"
)
WRAPPER_FIXTURE = """#!/usr/bin/env bash
set -eu
[[ $1 == --version ]]
service=${PWD##*/}
echo "$service" >> "$EVENTS"
if [[ $service == "$FAIL_SERVICE" ]]; then
    tries=$(grep -c "^$service$" "$EVENTS")
    if (( tries <= FAIL_ATTEMPTS )); then
        printf '%s\n' "$FAIL_OUTPUT" >&2
        exit 17
    fi
fi
echo 'Apache Maven 3.9.16'
"""


class MavenBootstrapTests(unittest.TestCase):
    def run_bootstrap(self, events, status=0, output="", failures=0, service="authorization-service"):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            script = root / "integration-tests/authorization-flow/bootstrap-maven.sh"
            script.parent.mkdir(parents=True)
            shutil.copyfile(SCRIPT, script)
            for name in ("authorization-service", "station-service"):
                wrapper = root / "services" / name / "mvnw"
                wrapper.parent.mkdir(parents=True)
                wrapper.write_text(WRAPPER_FIXTURE)
                wrapper.chmod(0o700)

            sleep = root / "sleep"
            sleep.write_text('#!/usr/bin/env bash\necho "sleep $1" >> "$EVENTS"\n')
            sleep.chmod(0o700)
            event_file = root / "events"
            result = subprocess.run(
                ["bash", str(script)],
                env={
                    **os.environ,
                    "PATH": f'{root}:{os.environ["PATH"]}',
                    "EVENTS": str(event_file),
                    "FAIL_SERVICE": service,
                    "FAIL_ATTEMPTS": str(failures),
                    "FAIL_OUTPUT": output,
                },
                text=True,
                capture_output=True,
                timeout=10,
            )
            self.assertEqual(result.returncode, status, result.stdout + result.stderr)
            self.assertEqual(event_file.read_text().splitlines(), events)
            if output:
                self.assertIn(output, result.stdout)

    def test_success_warms_both_wrappers_once(self):
        self.run_bootstrap(["authorization-service", "station-service"])

    def test_wget_rate_limit_retries(self):
        self.run_bootstrap(
            ["authorization-service", "sleep 10", "authorization-service", "station-service"],
            output=f"2026-12-03 ERROR 429: Too Many Requests.\nwget: Failed to fetch {CENTRAL_ARCHIVE}",
            failures=1,
        )

    def test_curl_rate_limit_on_second_wrapper_retries(self):
        self.run_bootstrap(
            ["authorization-service", "station-service", "sleep 10", "station-service"],
            output=f"curl: (22) The requested URL returned error: 429\ncurl: Failed to fetch {CENTRAL_ARCHIVE}",
            failures=1,
            service="station-service",
        )

    def test_persistent_java_rate_limit_exhausts_with_original_status(self):
        self.run_bootstrap(
            ["authorization-service", "sleep 10", "authorization-service", "sleep 20", "authorization-service"],
            status=17,
            output=f"java.io.IOException: Server returned HTTP response code: 429 for URL: {CENTRAL_ARCHIVE}",
            failures=3,
        )

    def test_other_failures_are_returned_without_retry(self):
        for output in (
            f"wget: Failed to fetch {CENTRAL_ARCHIVE}",
            f"Connection refused.\nwget: Failed to fetch {CENTRAL_ARCHIVE}",
            f"2026-12-03 ERROR 404: Not Found.\nwget: Failed to fetch {CENTRAL_ARCHIVE}",
            "2026-12-03 ERROR 429: Too Many Requests.\nwget: Failed to fetch https://mirror.example/apache-maven-bin.zip",
            "curl: (22) The requested URL returned error: 429\ncurl: Failed to fetch https://repo.maven.apache.org/maven2/dependency.jar",
            "Error: Could not find or load main class org.codehaus.plexus.classworlds.launcher.Launcher",
        ):
            with self.subTest(output=output):
                self.run_bootstrap(["authorization-service"], status=17, output=output, failures=1)


if __name__ == "__main__":
    unittest.main()
