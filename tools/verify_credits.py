#!/usr/bin/env python3
"""Validate the shipped offline attribution index and its text assets."""
from pathlib import Path
import sys

root = Path(sys.argv[1])
rows = [line.split("\t") for line in (root / "index.tsv").read_text(encoding="utf-8").splitlines() if line.strip()]
assert rows, "empty credits list"
for row in rows:
    assert len(row) == 5 and all(x.strip() for x in row), row
    title, author, license_name, filename, source = row
    assert Path(filename).name == filename and filename not in (".", ".."), filename
    assert source.startswith("https://"), source
    assert (root / filename).read_text(encoding="utf-8").strip(), filename
assert len(set(tuple(row) for row in rows)) == len(rows), "duplicate credit"
print(f"{len(rows)} credits; every referenced offline text is present and readable.")
