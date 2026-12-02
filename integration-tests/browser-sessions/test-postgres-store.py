import secrets
import selectors
import subprocess
import time
import unittest
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
SCHEMA = ROOT / "infrastructure/postgresql/browser-sessions/001-session-store.sql"


class PostgresSessionStoreTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.container = subprocess.check_output(
            ["docker", "run", "--rm", "--detach", "--network", "none", "-e",
             "POSTGRES_HOST_AUTH_METHOD=trust", "postgres:18.6"],
            text=True, timeout=60,
        ).strip()
        cls.addClassCleanup(subprocess.run, ["docker", "stop", cls.container],
                            capture_output=True, timeout=20, check=True)
        cls.psql = ["docker", "exec", "-i", cls.container, "psql", "-XqAt",
                    "-U", "postgres", "-v", "ON_ERROR_STOP=1"]
        deadline = time.monotonic() + 30
        while time.monotonic() < deadline:
            ready = subprocess.run(
                ["docker", "exec", cls.container, "pg_isready", "-h", "127.0.0.1"],
                capture_output=True, timeout=5,
            )
            if ready.returncode == 0:
                break
            time.sleep(0.2)
        else:
            raise RuntimeError("Session test database did not start")

        cls.execute("""
            CREATE ROLE bff_migrator NOLOGIN;
            CREATE ROLE bff_runtime NOLOGIN;
            GRANT CREATE ON DATABASE postgres TO bff_migrator;
            SET ROLE bff_migrator;
        """ + SCHEMA.read_text() + """
            GRANT USAGE ON SCHEMA voltgrid_bff TO bff_runtime;
            GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA voltgrid_bff TO bff_runtime;
        """)

    @classmethod
    def execute(cls, sql, *, runtime=False, error=None):
        if runtime:
            sql = "SET ROLE bff_runtime;\n" + sql
        result = subprocess.run(cls.psql, input=sql, text=True, capture_output=True, timeout=8)
        if error is not None:
            if result.returncode == 0 or error not in result.stderr:
                raise AssertionError(f"Expected {error!r}, received {result.stderr!r}")
        elif result.returncode != 0:
            raise AssertionError(f"Database command failed: {result.stderr}")
        return result.stdout.strip()

    def setUp(self):
        self.execute("TRUNCATE voltgrid_bff.session_grant, voltgrid_bff.session_envelope;")
        self.handle = f"decode('{secrets.token_hex(32)}', 'hex')"
        self.encrypted = "decode(repeat('a1', 64), 'hex')"

    def issue(self, ttl=3600):
        return self.execute(
            f"SELECT voltgrid_bff.issue_session({self.handle}, {ttl}, 'original', {self.encrypted});",
            runtime=True,
        )

    def test_rotation_is_revision_checked_and_preserves_expiry(self):
        expiry = self.issue()
        self.assertEqual(self.execute(
            f"SELECT voltgrid_bff.rotate_envelope({self.handle}, 1, 'rotated', {self.encrypted});",
            runtime=True,
        ), "t")
        self.assertEqual(self.execute(
            f"SELECT expires_at, revision, key_id FROM voltgrid_bff.read_session({self.handle});",
            runtime=True,
        ), f"{expiry}|2|rotated")
        self.assertEqual(self.execute(
            f"SELECT voltgrid_bff.rotate_envelope({self.handle}, 1, 'stale', {self.encrypted});",
            runtime=True,
        ), "f")
        self.assertEqual(self.execute(
            f"SELECT revision FROM voltgrid_bff.take_revoked_envelope({self.handle});", runtime=True,
        ), "")

    def test_logout_cannot_be_undone_by_an_in_flight_refresh(self):
        self.issue()
        with subprocess.Popen(
            self.psql, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True,
        ) as refresh:
            try:
                refresh.stdin.write(
                    "SET ROLE bff_runtime; BEGIN;\n"
                    f"SELECT revision FROM voltgrid_bff.lock_session({self.handle});\n"
                )
                refresh.stdin.flush()
                with selectors.DefaultSelector() as selector:
                    selector.register(refresh.stdout, selectors.EVENT_READ)
                    self.assertTrue(selector.select(timeout=5), "Refresh did not acquire the envelope lock")
                self.assertEqual(refresh.stdout.readline().strip(), "1")
                self.assertEqual(self.execute(
                    f"SELECT voltgrid_bff.revoke_grant({self.handle});", runtime=True,
                ), "t")
                self.assertEqual(self.execute(
                    f"SELECT revision FROM voltgrid_bff.read_session({self.handle});", runtime=True,
                ), "")
                self.take_while_refresh_holds_lock(refresh)
            finally:
                if refresh.poll() is None:
                    refresh.kill()

        self.assertEqual(self.execute(
            f"SELECT revision FROM voltgrid_bff.read_session({self.handle});", runtime=True,
        ), "")
        self.assertEqual(self.execute(
            f"SELECT revision FROM voltgrid_bff.take_revoked_envelope({self.handle});", runtime=True,
        ), "")

    def take_while_refresh_holds_lock(self, refresh):
        with subprocess.Popen(
            [*self.psql, "-c", "SET ROLE bff_runtime; SET application_name = 'session-logout-test'; "
             f"SELECT revision, key_id FROM voltgrid_bff.take_revoked_envelope({self.handle});"],
            stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True,
        ) as logout:
            try:
                deadline = time.monotonic() + 5
                while time.monotonic() < deadline and logout.poll() is None:
                    wait_type = self.execute(
                        "SELECT wait_event_type FROM pg_stat_activity WHERE application_name = 'session-logout-test';"
                    )
                    if wait_type == "Lock":
                        break
                    time.sleep(0.05)
                else:
                    self.fail("Logout did not wait for the held envelope lock")

                output, errors = refresh.communicate(
                    f"SELECT voltgrid_bff.rotate_envelope({self.handle}, 1, 'rotated', {self.encrypted});\n"
                    "COMMIT;\n", timeout=5,
                )
                self.assertEqual(refresh.returncode, 0, errors)
                self.assertEqual(output.strip(), "t")
                output, errors = logout.communicate(timeout=5)
                self.assertEqual(logout.returncode, 0, errors)
                self.assertEqual(output.strip(), "2|rotated")
            finally:
                if logout.poll() is None:
                    logout.kill()

    def test_expiry_reads_and_bounded_cleanup(self):
        self.execute(f"""
            INSERT INTO voltgrid_bff.session_envelope (handle_hash, expires_at, key_id, ciphertext)
            SELECT sha256(convert_to(number::text, 'UTF8')), '2000-01-01T00:00:00Z', 'expired', {self.encrypted}
            FROM generate_series(1, 120) AS number;
            INSERT INTO voltgrid_bff.session_grant SELECT handle_hash FROM voltgrid_bff.session_envelope;
        """)
        self.assertEqual(self.execute("""
            SELECT revision FROM voltgrid_bff.read_session(sha256(convert_to('1', 'UTF8')));
            SELECT voltgrid_bff.purge_expired_sessions();
            SELECT voltgrid_bff.purge_expired_sessions();
            SELECT voltgrid_bff.purge_expired_sessions();
        """, runtime=True), "100\n20\n0")
        self.assertEqual(self.execute("SELECT count(*) FROM voltgrid_bff.session_grant;"), "0")

    def test_capacity_and_duration_bounds(self):
        self.execute(f"""
            INSERT INTO voltgrid_bff.session_envelope (handle_hash, expires_at, key_id, ciphertext)
            SELECT sha256(convert_to(number::text, 'UTF8')), now() + interval '1 hour', 'active', {self.encrypted}
            FROM generate_series(1, 10000) AS number;
        """)
        self.execute(
            f"SELECT voltgrid_bff.issue_session({self.handle}, 28801, 'active', {self.encrypted});",
            runtime=True, error="Invalid session lifetime",
        )
        self.execute(
            f"SELECT voltgrid_bff.issue_session({self.handle}, 3600, 'active', {self.encrypted});",
            runtime=True, error="Session store capacity exhausted",
        )

    def test_runtime_has_no_direct_table_access_and_rejects_stale_snapshots(self):
        self.issue()
        self.execute("SELECT ciphertext FROM voltgrid_bff.session_envelope;", runtime=True,
                     error="permission denied")
        self.execute(
            f"BEGIN ISOLATION LEVEL REPEATABLE READ; SELECT * FROM voltgrid_bff.read_session({self.handle});",
            runtime=True, error="Session operations require read committed isolation",
        )


if __name__ == "__main__":
    unittest.main()
