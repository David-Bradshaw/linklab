import importlib.util
import io
import os
from pathlib import Path
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location("reader_demo", Path(__file__).with_name("reader-demo.py"))
demo = importlib.util.module_from_spec(spec)
spec.loader.exec_module(demo)


class ReaderDemoTest(unittest.TestCase):
    def setUp(self):
        self.env = patch.dict(os.environ, {"LINKLAB_ADMIN_TOKEN": "", "LINKLAB_DEMO_PASSWORD": "test-password"})
        self.env.start()
        self.addCleanup(self.env.stop)
        self.output = io.StringIO()
        self.stdout = patch("sys.stdout", self.output)
        self.stdout.start()
        self.addCleanup(self.stdout.stop)

    def test_new_admin_link_three_redirects_and_daily_stats(self):
        rows = [{"day": "2026-11-05", "clicks": 0}, {"day": "2026-11-06", "clicks": 0}, {"day": "2026-11-07", "clicks": 3}]
        with patch.object(demo, "request", side_effect=[
            (200, {"role": "ROLE_ADMIN", "token": "secret-jwt"}),
            (201, {"code": "abc123"}), (302, None), (302, None), (302, None), (200, rows)
        ]) as request:
            self.assertEqual(0, demo.main([]))
        self.assertEqual(6, request.call_count)
        self.assertEqual("/api/links/abc123/stats?days=3", request.call_args.args[1])
        self.assertNotIn("secret-jwt", self.output.getvalue())

    def test_existing_admin_is_logged_in_and_setup_needs_no_store(self):
        with patch.object(demo, "request", side_effect=[
            (409, None), (200, {"role": "ROLE_ADMIN", "token": "secret-jwt"}),
            (201, {"code": "abc123"}), (302, None)
        ]) as request:
            self.assertEqual(0, demo.main(["--setup-only", "--clicks", "1"]))
        self.assertEqual("/api/auth/login", request.call_args_list[1].args[1])
        self.assertFalse(any("/stats" in call.args[1] for call in request.call_args_list))

    def test_pending_store_is_reported_without_claiming_working_counts(self):
        with patch.dict(os.environ, {"LINKLAB_ADMIN_TOKEN": "existing-jwt"}), patch.object(demo, "request", side_effect=[
            (201, {"code": "abc123"}), (302, None), (501, None)
        ]):
            self.assertEqual(2, demo.main(["--clicks", "1"]))
        self.assertIn("HTTP 501", self.output.getvalue())

    def test_non_admin_account_is_rejected(self):
        with patch.object(demo, "request", return_value=(200, {"role": "ROLE_USER", "token": "user-token"})):
            with self.assertRaisesRegex(RuntimeError, "not an admin"):
                demo.main([])

    def test_redirect_failures_do_not_claim_clicks_were_sent(self):
        with patch.dict(os.environ, {"LINKLAB_ADMIN_TOKEN": "existing-jwt"}), patch.object(demo, "request", side_effect=[
            (201, {"code": "abc123"}), (404, None)
        ]):
            with self.assertRaisesRegex(RuntimeError, "expected HTTP 302, got 404"):
                demo.main(["--clicks", "1"])


if __name__ == "__main__":
    unittest.main()
