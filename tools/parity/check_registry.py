#!/usr/bin/env python3
"""Fail when a registry declares the same key twice.

A duplicate key makes the runtime audit throw and the app die at start up, and it is easy to
introduce when a block set is added by hand. This runs in CI before the Gradle build, so the
mistake is caught on the push rather than on the phone.
"""

import pathlib
import re
import sys

ROOT = pathlib.Path("app/src/main/java/dev/opencraft")

BLOCK_PATTERNS = [
    r'\bblock\("([a-z0-9_]+)"\)',
    r'\b(?:stone|stoneBrick|soil|ore|mineral|log|planks|leaves|sapling|plant|flower|crop)'
    r'\("([a-z0-9_]+)"',
    r'new Block0\("([a-z0-9_]+)"',
]
ITEM_PATTERNS = [
    r'\b(?:mat|stack|food|tool|armor|armour|blockItem)\("([a-z0-9_]+)"',
    r'\bregister\("([a-z0-9_]+)"',
]
BIOME_PATTERNS = [r'\bbiome\("([a-z0-9_]+)"']

TARGETS = [
    ("blocks", ROOT / "world" / "Blocks.java", BLOCK_PATTERNS),
    ("items", ROOT / "item" / "Items.java", ITEM_PATTERNS),
    ("biomes", ROOT / "world" / "gen" / "Biomes.java", BIOME_PATTERNS),
]


def main():
    failures = 0
    for name, path, patterns in TARGETS:
        if not path.is_file():
            print("MISSING registry source: %s" % path)
            failures += 1
            continue
        text = path.read_text(encoding="utf-8")
        seen = {}
        duplicates = {}
        for pattern in patterns:
            for key in re.findall(pattern, text):
                if key in seen:
                    duplicates.setdefault(key, 1)
                    duplicates[key] += 1
                seen[key] = True
        print("%-8s %d declared keys, %d duplicate(s)" % (name, len(seen), len(duplicates)))
        for key in sorted(duplicates):
            print("  duplicate key: %s" % key)
            failures += 1

    if failures:
        print("registry check FAILED")
        return 1
    print("registry check passed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
