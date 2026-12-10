# Parity harness

Two scripts measure the distance between this repository and the pinned reference
(see `docs/RESEARCH.md`):

- `fetch_catalogue.py` downloads the reference lists from the Minecraft Wiki API and writes one
  text file per category into `catalogue/`.
- `compare_catalogue.py` reads those files, extracts the content keys declared in the Java
  registries, and writes a Markdown report of matched, missing and extra entries.

Nothing here judges quality. It answers one question per category: **which entries does the
reference have that this repository does not?**

## Usage

```bash
python3 tools/parity/fetch_catalogue.py            # refresh catalogue/ from the wiki
python3 tools/parity/fetch_catalogue.py --refresh  # ignore the cache
python3 tools/parity/compare_catalogue.py --report parity-report.md
```

`compare_catalogue.py` exits 0 even when entries are missing, because the project is openly
incomplete; the report is the product. It exits 2 only when it cannot read the sources it
needs, so a broken harness cannot masquerade as a passing one.

## Catalogue format

One file per category in `catalogue/`, one entry per line, `#` for comments. Entries are the
reference's English names, because that is what the wiki lists. `compare_catalogue.py`
normalises both sides to a snake_case key (`Light Blue Wool` and `light_blue_wool` both become
`light_blue_wool`) so names and registry keys are comparable.

## What is extracted from the Java side

| Registry | Patterns |
| --- | --- |
| `Blocks.java` | `block("key")`, the `stone/stoneBrick/soil/ore/mineral/log/planks/leaves/sapling/plant/flower/crop("key")` helpers, `new Block0("key", ...)` |
| `Items.java` | `mat/stack/food/tool/armor/blockItem("key")`, plus literal `register("key", ...)` |
| `Biomes.java` | `biome("key", ...)` |

Registries that do not exist yet (mobs, structures, enchantments, effects, commands, particles,
advancements, sounds, tags) report as fully missing, which is the truth today.

## Accuracy, honestly

Extraction is link-derived, and the wiki is not designed as a dataset. Current limits:

- The block list is transcluded on the `Block` page, so block extraction undercounts.
- The `Item` page links items from prose and tables in several shapes, so it overcounts.
- Biome rows link related articles, so extraction is checked against the verified count (67)
  and the report prints an extraction warning whenever the two disagree.

`compare_catalogue.py` therefore prints an extraction warning for any category whose extracted
count disagrees with a count verified by reading the page. Treat a warned category as advisory
and a matching one as a measurement. The next harness task is to read the exact list pages
(`List of blocks`, the item and biome ID tables, the command and gamerule tables) instead of
extracting links from article pages.

## Rules

- The harness never edits the registries. It reports.
- A category with no catalogue file is reported as `NO CATALOGUE`, never as `PASS`.
- Counts are reported alongside the diff so `docs/INVENTORY.md` can quote a measured number
  instead of an estimate.
