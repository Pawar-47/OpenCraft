#!/usr/bin/env python3
"""Download the reference content catalogue from the Minecraft Wiki API.

Usage:
    python3 tools/parity/fetch_catalogue.py [--refresh] [--out DIR]

Writes one file per category under tools/parity/catalogue/. Only bullet-list entries are
taken from each page, which is where the wiki keeps its content lists; infobox and prose links
are ignored so the catalogue does not fill up with unrelated article names.

No third party dependency: only the standard library is used.
"""

import argparse
import json
import pathlib
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

API = "https://minecraft.wiki/api.php"
USER_AGENT = "OpenCraft-parity-harness/1.0 (+https://github.com/Pawar-47/OpenCraft)"

# category -> wiki page whose bullet lists hold that category's entries
PAGES = {
    "biomes": "Biome",
    "blocks": "Block",
    "items": "Item",
    "mobs": "Mob",
    "structures": "Structure",
    "effects": "Effect",
    "enchantments": "Enchantment",
    "commands": "Commands",
    "particles": "Particle",
    "gamerules": "Game_rule",
}

BULLET_LINK = re.compile(r"^[#*:;]+\s*\[\[([^\]\|#]+)(?:\|[^\]]*)?\]\]")
# The wiki lists content in three shapes: plain internal links, external links to
# minecraft.wiki/w/Name, and link templates such as {{BlockLink|Name}}.
LINK_PATTERNS = [
    re.compile(r"\[\[([^\]\|#]+?)(?:\|[^\]]*)?\]\]"),
    re.compile(r"\[https?://minecraft\.wiki/w/([A-Za-z0-9_%\.\-]+?)(?:\s[^\]]*)?\]"),
    re.compile(r"\{\{[A-Za-z]*[Ll]ink\|([A-Za-z0-9_ '\.\-]+?)(?:\|[^}]*)?\}\}"),
]
NAMESPACE = re.compile(r"^(file|image|category|template|special|help|tutorial|wikipedia|wikt"
                       r"|module|user|talk|forum|mcwiki):", re.IGNORECASE)
PARENTHETICAL = re.compile(r"\s*\([^)]*\)\s*$")
# Article titles that appear on every page but are not content entries.
NOISE = {
    "java edition", "bedrock edition", "legacy console edition", "new nintendo 3ds edition",
    "minecraft education", "minecraftedu", "china edition", "joke versions",
    "planned versions", "development versions", "version history", "main article",
    "see also", "navigation", "references", "issues", "gallery", "history", "trivia",
    "quotes", "videos", "achievements", "advancements", "categories", "editions",
}


def fetch_wikitext(page, retries=3):
    query = urllib.parse.urlencode({
        "action": "parse",
        "page": page,
        "prop": "wikitext",
        "format": "json",
        "formatversion": "2",
    })
    url = API + "?" + query
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    for attempt in range(1, retries + 1):
        try:
            with urllib.request.urlopen(request, timeout=60) as response:
                payload = json.load(response)
            if "error" in payload:
                raise RuntimeError(payload["error"].get("info", "wiki API error"))
            return payload["parse"]["wikitext"]
        except (urllib.error.URLError, RuntimeError, KeyError, TimeoutError) as error:
            if attempt == retries:
                raise SystemExit("cannot fetch %s: %s" % (page, error))
            time.sleep(2 * attempt)
    return ""


def entries(wikitext):
    """Collect the entry that starts each list item or table row.

    The wiki keeps its content catalogues in bullet lists and tables. A row may link to
    related articles as well ("Ocean" row links kelp, gravel and drowned), so only the first
    link on the line is taken: that is the entry itself. Scanning whole pages or every link
    would report several hundred "biomes" against a reference of 67.
    """
    found = set()
    for line in wikitext.splitlines():
        stripped = line.lstrip()
        if not stripped or stripped[0] not in "*#|!":
            continue
        cleaned = _strip_references(stripped)
        first = None
        for pattern in LINK_PATTERNS:
            match = pattern.search(cleaned)
            if match and (first is None or match.start() < first.start()):
                first = match
        if first is None:
            continue
        title = first.group(1).strip().replace("%27", "'").replace("_", " ")
        if not title or NAMESPACE.match(title):
            continue
        if "%" in title or "§" in title or title.startswith("#"):
            continue
        title = PARENTHETICAL.sub("", title).strip()
        if not title or not title[0].isalnum():
            continue
        if title.lower() in NOISE or "edition" in title.lower():
            continue
        found.add(title)
    return sorted(found)


def _strip_references(line):
    """Drop <ref>...</ref> blocks so citations do not contribute names."""
    return re.sub(r"<ref[^>]*>.*?</ref>", "", line)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--refresh", action="store_true",
                        help="ignore cached files and fetch every page again")
    parser.add_argument("--out", default="tools/parity/catalogue",
                        help="directory to write the catalogue into")
    parser.add_argument("--only", default=None,
                        help="fetch a single category, e.g. biomes")
    args = parser.parse_args()

    out_dir = pathlib.Path(args.out)
    out_dir.mkdir(parents=True, exist_ok=True)

    selected = {args.only: PAGES[args.only]} if args.only in PAGES else PAGES
    if args.only and args.only not in PAGES:
        raise SystemExit("unknown category: %s" % args.only)

    for category, page in selected.items():
        target = out_dir / (category + ".txt")
        if target.is_file() and not args.refresh and target.stat().st_size > 0:
            print("%-12s cached (%d entries)" % (category, count(target)))
            continue
        wikitext = fetch_wikitext(page)
        names = entries(wikitext)
        header = "# %s: entries from https://minecraft.wiki/w/%s\n" % (category, page)
        target.write_text(header + "\n".join(names) + "\n", encoding="utf-8")
        print("%-12s %d entries written from %s" % (category, len(names), page))


def count(path):
    return sum(1 for line in path.read_text(encoding="utf-8").splitlines()
               if line.strip() and not line.startswith("#"))


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        sys.exit(130)
