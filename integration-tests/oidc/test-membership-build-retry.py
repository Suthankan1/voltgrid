import os
import subprocess
import tempfile
import unittest
from pathlib import Path


SCRIPT = Path(__file__).resolve().with_name("run-membership-lifecycle.sh")
COMMAND_FIXTURE = r"""#!/usr/bin/env bash
set -eu
build_fixture() {
    echo build >> "$EVENTS"
    if [[ $BUILD_MODE == broken ]]; then
        echo "Compilation failed" >&2
        exit 1
    fi
    if [[ $BUILD_MODE == throttled ]] ||
        [[ $BUILD_MODE == transient && $(grep -c '^build$' "$EVENTS") == 1 ]]; then
        echo 'java.io.IOException: Server returned HTTP response code: 429 for URL: https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.16/apache-maven-3.9.16-bin.tar.gz' >&2
        exit 1
    fi
}
case "${0##*/}" in
    docker)
        case " $* " in
            *" build "*) build_fixture ;;
            *" up "*" --no-build "*) echo up >> "$EVENTS" ;;
            *" up "*" --build "*) build_fixture; echo up >> "$EVENTS" ;;
            *" ps "*) printf 'station-service exited unhealthy 17\n' ;;
            *" down "*) echo down >> "$EVENTS" ;;
        esac
        ;;
    curl)
        if [[ $STARTUP_EXIT != 0 && "$*" == *actuator/health* ]]; then
            exit "$STARTUP_EXIT"
        fi
        ;;
    sleep) echo "sleep $1" >> "$EVENTS" ;;
    node)
        if [[ $1 == integration-tests/oidc/membership-lifecycle.mjs ]]; then
            echo journey >> "$EVENTS"
            exit "$JOURNEY_EXIT"
        fi
        ;;
esac
"""


class MembershipBuildRetryTests(unittest.TestCase):
    def run_fixture(self, build_mode, expected_events, expected_code=0, journey_exit=0, startup_exit=0):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            shim = root / "command-fixture"
            shim.write_text(COMMAND_FIXTURE)
            shim.chmod(0o700)
            for command in ("docker", "sleep", "curl", "node"):
                (root / command).symlink_to(shim)
            event_log = root / "events"
            result = subprocess.run(
                ["bash", str(SCRIPT)],
                env={
                    **os.environ,
                    "PATH": f"{root}:{os.environ['PATH']}",
                    "EVENTS": str(event_log),
                    "BUILD_MODE": build_mode,
                    "JOURNEY_EXIT": str(journey_exit),
                    "STARTUP_EXIT": str(startup_exit),
                    "GITHUB_ACTIONS": "",
                },
                capture_output=True,
                text=True,
                timeout=10,
            )
            self.assertEqual(result.returncode, expected_code, result.stdout + result.stderr)
            self.assertEqual(event_log.read_text().splitlines(), expected_events)
            return result

    def test_success_builds_and_runs_once(self):
        self.run_fixture("healthy", ["build", "up", "journey", "down"])

    def test_wrapper_rate_limit_retries_before_startup(self):
        self.run_fixture("transient", ["build", "sleep 10", "build", "up", "journey", "down"])

    def test_persistent_rate_limit_stops_before_startup(self):
        self.run_fixture("throttled", ["build", "sleep 10", "build", "sleep 20", "build", "down"], 1)

    def test_unrelated_build_failure_is_not_retried(self):
        self.run_fixture("broken", ["build", "down"], 1)

    def test_startup_failure_prints_phase_and_service_state_before_cleanup(self):
        result = self.run_fixture("healthy", ["build", "up", "down"], 17, startup_exit=17)
        self.assertIn("Waiting for fixture readiness at http://127.0.0.1:18080/actuator/health", result.stdout)
        self.assertIn("failed in phase startup (exit 17)", result.stderr)
        self.assertIn("station-service exited unhealthy 17", result.stderr)

    def test_membership_failure_is_propagated_without_retry(self):
        self.run_fixture("healthy", ["build", "up", "journey", "down"], 3, journey_exit=3)


if __name__ == "__main__":
    unittest.main()
