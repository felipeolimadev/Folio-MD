#!/usr/bin/env python3
"""Validate OAuth Web client ID syntax without ever displaying the secret value."""

from __future__ import annotations

import os
import re
import sys

_CLIENT_ID = re.compile(r"[0-9]+-[A-Za-z0-9_-]+\.apps\.googleusercontent\.com")


def classify_client_id(value: str | None) -> str:
    normalized = (value or "").strip()
    if not normalized:
        return "missing"
    return "valid" if _CLIENT_ID.fullmatch(normalized) else "invalid"


def main() -> int:
    result = classify_client_id(os.environ.get("MATERIAL_GOOGLE_WEB_CLIENT_ID"))
    if result == "missing":
        print("::warning::OAuth Web client ID is not configured; this APK will work offline only.")
        return 0
    if result == "invalid":
        print("::error::Configured OAuth Web client ID has an invalid format; value withheld.")
        return 1
    print("OAuth Web client ID format validated; value withheld.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
