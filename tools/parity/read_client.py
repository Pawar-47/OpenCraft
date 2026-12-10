#!/usr/bin/env python3
"""Measure a local copy of the reference client and report the gap against this project.

The reference client is Mojang's proprietary build. It is never committed, never packaged and
never copied from: an extracted copy sits in ``client/`` only on the machine of whoever wants to
measure it, and ``.gitignore`` keeps it out of this repository. What this tool does is read the
names and shapes the reference registers and compare them with our own tables, which is exactly
the "is every block there?" question in ``docs/RESEARCH.md``.

It reads, and only reads:

  version.json                          the exact reference version and data version
  assets/minecraft/blockstates/*.json   one file per block, so the file names are the block ids
  assets/minecraft/items/*.json         one file per item
  data/minecraft/worldgen/biome/*.json  one file per biome
  data/minecraft/recipe/**              crafting recipes
  data/minecraft/loot_table/**          loot tables
  data/minecraft/tags/block/*.json      block tags: mineable/pickaxe, stairs, slabs and the rest
  assets/minecraft/blockstates/*.json   the state properties each block declares

Usage:

  python3 tools/parity/read_client.py
  python3 tools/parity/read_client.py --client client --write docs/CLIENT-GAP.md
  python3 tools/parity/read_client.py --list-missing blocks

This is a report, not a gate: it exits 0 when it ran, and 2 when there is no client to read, so
it can sit in CI without the folder and be run by hand when the folder is there.
"""

import argparse
import collections
import json
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
ENGINE = ROOT / "app/src/main/java/dev/opencraft"

# The same patterns tools/parity/check_registry.py uses, so both tools count the same keys.
OURS = [
    ("blocks", ENGINE / "world" / "Blocks.java", [
        r'\bblock\("([a-z0-9_]+)"\)',
        r'\b(?:stone|stoneBrick|soil|ore|mineral|log|planks|leaves|sapling|plant|flower|crop)'
        r'\("([a-z0-9_]+)"',
        r'new Block0\("([a-z0-9_]+)"',
    ]),
    ("items", ENGINE / "item" / "Items.java", [
        r'\b(?:mat|stack|food|tool|armor|armour|blockItem)\("([a-z0-9_]+)"',
        r'\bregister\("([a-z0-9_]+)"',
    ]),
    ("biomes", ENGINE / "world" / "gen" / "Biomes.java", [
        r'\bbiome\("([a-z0-9_]+)"',
    ]),
]

STATE_PROPERTY = re.compile(r"(?:^|,)\s*([a-z_]+)\s*=")


def our_keys(path, patterns):
    """@return the keys our registry source declares, or None when the file is missing."""
    if not path.is_file():
        return None
    text = path.read_text(encoding="utf-8")
    keys = set()
    for pattern in patterns:
        keys.update(re.findall(pattern, text))
    return keys


def reference_ids(directory):
    if not directory.is_dir():
        return []
    return sorted(path.stem for path in directory.glob("*.json"))


def count_files(directory):
    if not directory.is_dir():
        return 0
    return sum(1 for _ in directory.rglob("*.json"))


def state_properties(blockstates):
    """Census the state properties and the variant count of every block state file."""
    properties = collections.Counter()
    variants_per_block = {}
    for path in blockstates.glob("*.json"):
        try:
            data = json.loads(path.read_text(encoding="utf-8"))
        except (OSError, ValueError):
            continue
        names = set()
        variant_count = 0
        for key, value in (data.get("variants") or {}).items():
            variant_count += 1 if isinstance(value, dict) else len(value)
            for name, _ in STATE_PROPERTY.findall(key):
                names.add(name)
        multipart = data.get("multipart") or []
        variant_count += len(multipart)
        for part in multipart:
            when = part.get("when") or {}
            for name in when:
                if name not in ("OR", "AND"):
                    names.add(name)
        properties.update(names)
        variants_per_block[path.stem] = variant_count
    return properties, variants_per_block


FAMILIES = [
    "_stairs", "_slab", "_wall", "_fence", "_fence_gate", "_door", "_trapdoor", "_button",
    "_pressure_plate", "_sign", "_wall_sign", "_hanging_sign", "_wall_hanging_sign", "_shelf",
    "_banner", "_wall_banner", "_bed", "_candle", "_candle_cake", "_carpet", "_wool",
    "_concrete", "_concrete_powder", "_terracotta", "_glazed_terracotta", "_stained_glass",
    "_stained_glass_pane", "_shulker_box", "_bricks", "_coral", "_coral_block", "_coral_fan",
    "_coral_wall_fan",
]


def families(client, ours_blocks, lines):
    """Groups the reference block ids by geometry family, so the gap is a queue per shape."""
    def say(text=""):
        print(text)
        lines.append(text)

    blocks = reference_ids(client / "assets/minecraft/blockstates")
    grouped = collections.defaultdict(list)
    for key in blocks:
        for family in FAMILIES:
            if key.endswith(family) and len(key) > len(family):
                grouped[family].append(key)
                break
        else:
            grouped["single blocks"].append(key)

    say("## Block families")
    say()
    say("Each row is one geometry family: the reference count, how many of them this project",
        )
    say("already registers, and the missing members that completing the family would add.")
    say()
    say("| Family | Reference | Ours | Missing |")
    say("| --- | --- | --- | --- |")
    for family in sorted(grouped, key=lambda name: -len(grouped[name])):
        members = grouped[family]
        missing = [key for key in members if key not in ours_blocks]
        say("| `%s` | %d | %d | %d |"
            % (family, len(members), len(members) - len(missing), len(missing)))
    say()
    say("`--list-missing blocks` prints the ids themselves, which is the work queue.")
    say()


    def say(text=""):
        print(text)
        lines.append(text)

    say("# Gap against a local reference client")
    say()
    say("Generated by `tools/parity/read_client.py`. Nothing in the reference client is copied")
    say("into this project: the tool only counts what it registers and compares the names with")
    say("our own tables. The client folder itself is ignored by git.")
    say()

    version_file = client / "version.json"
    if version_file.is_file():
        try:
            version = json.loads(version_file.read_text(encoding="utf-8"))
        except ValueError:
            version = {}
        pack = version.get("pack_version") or {}
        say("## The version this copy is")
        say()
        say("| Field | Value |")
        say("| --- | --- |")
        say("| id | `%s` |" % version.get("id", "?"))
        say("| name | %s |" % version.get("name", "?"))
        say("| world (data) version | %s |" % version.get("world_version", "?"))
        say("| resource pack format | %s.%s |"
            % (pack.get("resource_major", "?"), pack.get("resource_minor", "?")))
        say("| data pack format | %s.%s |"
            % (pack.get("data_major", "?"), pack.get("data_minor", "?")))
        say("| build time | %s |" % version.get("build_time", "?"))
        say()
        if version.get("id") != "26.4":
            say("This copy is **not** the pinned reference (`26.4` in `docs/RESEARCH.md`), so its")
            say("counts are a lower bound for the pin, not the pin itself. Deprecated content")
            say("that 26.4 removed would still be counted here.")
            say()

    assets = client / "assets/minecraft"
    data = client / "data/minecraft"
    blockstates = assets / "blockstates"
    blocks = reference_ids(blockstates)
    reference = {
        "blocks": blocks,
        "items": reference_ids(assets / "items"),
        "biomes": reference_ids(data / "worldgen" / "biome"),
    }

    say("## What the reference registers")
    say()
    say("| Registry | Entries | Source in the client |")
    say("| --- | --- | --- |")
    say("| Blocks | %d | `assets/minecraft/blockstates` |" % len(reference["blocks"]))
    say("| Items | %d | `assets/minecraft/items` |" % len(reference["items"]))
    say("| Biomes | %d | `data/minecraft/worldgen/biome` |" % len(reference["biomes"]))
    say("| Recipes | %d | `data/minecraft/recipe` |" % count_files(data / "recipe"))
    say("| Loot tables | %d | `data/minecraft/loot_table` |" % count_files(data / "loot_table"))
    say("| Block tags | %d | `data/minecraft/tags/block` |"
        % len(reference_ids(data / "tags" / "block")))
    say("| Enchantments | %d | `data/minecraft/enchantment` |"
        % len(reference_ids(data / "enchantment")))
    say()

    say("## What this project registers")
    say()
    say("| Registry | Ours | Reference | Matched | Missing | Ours only |")
    say("| --- | --- | --- | --- | --- | --- |")
    missing_lists = {}
    for name, path, patterns in OURS:
        ours = our_keys(path, patterns)
        if ours is None:
            say("| %s | registry source missing | %d | - | - | - |"
                % (name, len(reference[name])))
            continue
        reference_set = set(reference[name])
        missing = sorted(reference_set - ours)
        extra = sorted(ours - reference_set)
        missing_lists[name] = missing
        say("| %s | %d | %d | %d | %d | %d |"
            % (name, len(ours), len(reference_set),
               len(ours & reference_set), len(missing), len(extra)))
    say()

    properties, variants_per_block = state_properties(blockstates)
    over_byte = sorted(key for key, count in variants_per_block.items() if count > 256)
    over_nibble = sorted(key for key, count in variants_per_block.items() if count > 16)
    say("## Block states")
    say()
    say("| Measure | Value |")
    say("| --- | --- |")
    say("| Distinct state properties in the reference | %d |" % len(properties))
    say("| Blocks with more than 16 states | %d |" % len(over_nibble))
    say("| Blocks with more than 256 states | %d |" % len(over_byte))
    say()
    say("Most common properties: %s"
        % ", ".join("`%s` (%d)" % pair for pair in properties.most_common(12)))
    say()
    if over_byte:
        say("These blocks cannot be expressed by one meta byte and need typed states: %s."
            % ", ".join("`%s` (%d)" % (key, variants_per_block[key]) for key in over_byte[:12]))
        say()

    for name in ("blocks", "items", "biomes"):
        missing = missing_lists.get(name)
        if not missing:
            continue
        say("## Missing %s" % name)
        say()
        say("%d registered by the reference and absent here." % len(missing))
        say()
        say(", ".join("`%s`" % key for key in missing[:120]))
        if len(missing) > 120:
            say()
            say("... and %d more." % (len(missing) - 120))
        say()


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--client", default="client",
                        help="path to an extracted reference client (default: client)")
    parser.add_argument("--write", metavar="PATH",
                        help="also write the report to this file")
    parser.add_argument("--catalogue", metavar="PATH",
                        help="also write the family catalogue of the reference to this file")
    parser.add_argument("--list-missing", choices=["blocks", "items", "biomes"],
                        help="print only the ids of one registry that the reference has and we lack")
    parser.add_argument("--limit", type=int, default=0,
                        help="with --list-missing, how many to print (0 is all)")
    args = parser.parse_args()

    client = pathlib.Path(args.client)
    if not client.is_dir():
        print("no reference client at %s" % client, file=sys.stderr)
        print("place an extracted copy there, or pass --client PATH", file=sys.stderr)
        return 2

    if args.list_missing:
        for name, path, patterns in OURS:
            if name != args.list_missing:
                continue
            ours = our_keys(path, patterns) or set()
            directories = {
                "blocks": client / "assets/minecraft/blockstates",
                "items": client / "assets/minecraft/items",
                "biomes": client / "data/minecraft/worldgen/biome",
            }
            missing = sorted(set(reference_ids(directories[name])) - ours)
            shown = missing if args.limit <= 0 else missing[:args.limit]
            for key in shown:
                print(key)
            print("%d missing from %s" % (len(missing), name), file=sys.stderr)
        return 0

    lines = []
    report(client, lines)

    if args.catalogue:
        blocks_path = ENGINE / "world" / "Blocks.java"
        ours_blocks = our_keys(blocks_path, OURS[0][2]) or set()
        catalogue = list(lines)
        families(client, ours_blocks, catalogue)
        target = pathlib.Path(args.catalogue)
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text("\n".join(catalogue) + "\n", encoding="utf-8")
        print("wrote %s" % target)

    if args.write:
        target = pathlib.Path(args.write)
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text("\n".join(lines) + "\n", encoding="utf-8")
        print("wrote %s" % target)
    return 0


if __name__ == "__main__":
    sys.exit(main())
