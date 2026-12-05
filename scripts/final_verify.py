#!/usr/bin/env python3
"""Retired Phase I verifier.

This script encoded obsolete test totals and wrote frozen result paths. It is
intentionally non-operational. Use the versioned release-closure verification
record and documented current commands instead.
"""
import sys

print(
    "Retired: this Phase I verifier used stale assumptions and could overwrite "
    "historical evidence. No checks were run and no files were written. See "
    "docs/RELEASE_CLOSURE_VERIFICATION.md.",
    file=sys.stderr,
)
raise SystemExit(2)
