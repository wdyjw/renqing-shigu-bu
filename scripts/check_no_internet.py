#!/usr/bin/env python3
"""Fail CI if the merged AndroidManifest declares INTERNET.

Usage:
    python3 scripts/check_no_internet.py <path-to-AndroidManifest.xml>
"""

from __future__ import annotations

import sys
import xml.etree.ElementTree as ET

ANDROID_NS = "{http://schemas.android.com/apk/res/android}"
INTERNET = "android.permission.INTERNET"


def main(path: str) -> int:
    try:
        root = ET.parse(path).getroot()
    except (OSError, ET.ParseError) as error:
        print(f"ERROR: cannot read manifest {path}: {error}", file=sys.stderr)
        return 2

    permissions = [
        element.get(f"{ANDROID_NS}name", "")
        for element in root.findall("uses-permission")
    ]
    if INTERNET in permissions:
        print(f"ERROR: {INTERNET} found in {path}", file=sys.stderr)
        return 1

    print(f"OK: no INTERNET permission in {path}")
    return 0


if __name__ == "__main__":
    if len(sys.argv) != 2:
        print(__doc__)
        sys.exit(2)
    sys.exit(main(sys.argv[1]))
