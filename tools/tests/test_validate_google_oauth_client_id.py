import contextlib
import io
import os
import unittest
from unittest.mock import patch

from tools.validate_google_oauth_client_id import classify_client_id, main


class GoogleOAuthClientIdTests(unittest.TestCase):
    def test_valid_google_web_client_id(self):
        self.assertEqual(
            "valid",
            classify_client_id("123456789012-example_client-id.apps.googleusercontent.com"),
        )

    def test_trims_whitespace(self):
        self.assertEqual(
            "valid",
            classify_client_id(" 123456789012-example.apps.googleusercontent.com\n"),
        )

    def test_missing_configuration_is_offline_only(self):
        self.assertEqual("missing", classify_client_id(None))
        self.assertEqual("missing", classify_client_id("  "))

    def test_uuid_and_arbitrary_values_are_rejected(self):
        self.assertEqual("invalid", classify_client_id("9300ad15-148f-474f-8c30-b51c00d62616"))
        self.assertEqual("invalid", classify_client_id("client-secret"))

    def test_main_never_prints_invalid_value(self):
        secret_value = "9300ad15-148f-474f-8c30-b51c00d62616"
        output = io.StringIO()
        with patch.dict(os.environ, {"MATERIAL_GOOGLE_WEB_CLIENT_ID": secret_value}):
            with contextlib.redirect_stdout(output):
                self.assertEqual(1, main())
        self.assertNotIn(secret_value, output.getvalue())
        self.assertIn("value withheld", output.getvalue())

    def test_main_validates_without_echoing_valid_value(self):
        client_id = "123456789012-example_client-id.apps.googleusercontent.com"
        output = io.StringIO()
        with patch.dict(os.environ, {"MATERIAL_GOOGLE_WEB_CLIENT_ID": client_id}, clear=True):
            with contextlib.redirect_stdout(output):
                self.assertEqual(0, main())
        self.assertNotIn(client_id, output.getvalue())
        self.assertIn("value withheld", output.getvalue())

    def test_main_warns_when_not_configured(self):
        output = io.StringIO()
        with patch.dict(os.environ, {}, clear=True):
            with contextlib.redirect_stdout(output):
                self.assertEqual(0, main())
        self.assertIn("offline only", output.getvalue())


if __name__ == "__main__":
    unittest.main()
