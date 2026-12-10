# Catalogue of the reference client

The folder `client/` is an extracted copy of the reference **Java Edition client**. It is Mojang's
proprietary build, so it is **never committed, never packaged and never copied from** — `.gitignore`
keeps it out of this repository, and no texture, model, sound or class file from it may enter the
project. What it is used for is measurement: the names and shapes the reference registers, which is the
"is every block there?" question in `docs/RESEARCH.md`. `tools/parity/read_client.py` reads a local copy
and writes the gap report; it is a report, not a gate, so CI runs without the folder.

## The copy that was measured

| Field | Value |
| --- | --- |
| id | `26.3-pre-1` |
| name | 26.3 Pre-Release 1 |
| world (data) version | `5017` |
| resource pack format | `97.1` |
| data pack format | `119.0` |
| build time | 2026-09-01 |
| signature | `META-INF/MOJANGCS.RSA`, `net/minecraft/**` classes, `data/minecraft/**` |

This is **not** the pinned `26.4` (`docs/RESEARCH.md`): it is the pre-release before it. Its counts
are therefore a lower bound for the pin — content that 26.4 added is not in this copy, and content 26.4
removed is still counted here. Every row below says which version it was measured against.

## Registry totals

Measured by listing the reference's own registry files. One file per entry, so the file count is the
entry count.

| Registry | Reference | Where it lives in the client |
| --- | --- | --- |
| Blocks | **1288** | `assets/minecraft/blockstates/*.json` |
| Items | **1658** | `assets/minecraft/items/*.json` |
| Biomes | **67** | `data/minecraft/worldgen/biome/*.json` |
| Recipes | **2042** | `data/minecraft/recipe/**` |
| Loot tables | **1447** | `data/minecraft/loot_table/**` |
| Block tags | **296** | `data/minecraft/tags/block/*.json` |
| Enchantments | **43** | `data/minecraft/enchantment/*.json` |

The client also carries 44 data directories besides blocks and items, including `advancement`,
`damage_type`, `enchantment_provider`, `instrument`, `jukebox_song`, `painting_variant`, `predicate`,
`structure`, `trim_material`, `trim_pattern`, `wolf_variant` and `worldgen`.

## Where this project stands

| Registry | Ours | Reference | State |
| --- | --- | --- | --- |
| Biomes | 68 | 67 | `DONE` for the reference set: all 67 ids are registered, plus `ice_caves`, which is our own addition and is recorded as a deliberate deviation |
| Blocks | 792 | 1288 | `PARTIAL`: the missing 496 are listed by family below |
| Items | block items are generated per block, plus materials, food, tools and armour | 1658 | `PARTIAL` |
| Recipes | shaped and shapeless over 3x3 | 2042 | `PARTIAL` |
| Loot tables | none | 1447 | `PLANNED` |
| Enchantments | none | 43 | `PLANNED` |
| Block tags | none | 296 | `PLANNED` |

## Block families still missing

Grouped the way the reference groups them, so each row is one mesher shape away from being filled.
Counts are printed exactly by `python3 tools/parity/read_client.py --catalogue docs/CLIENT-CATALOG.md`
for the copy on the machine; the names below are the families that list contains.

| Family | Reference names | What completing it needs |
| --- | --- | --- |
| Doors | `<wood>_door`, `iron_door`, `copper_door` and its three oxidation states with waxed forms | A door shape: two cells high, hinged, open and closed |
| Trapdoors | `<wood>_trapdoor`, `iron_trapdoor`, `copper_trapdoor` with oxidation and waxed forms | A trapdoor shape: half-block plate that swings |
| Fence gates | `<wood>_fence_gate` | A gate shape that opens |
| Buttons and pressure plates | `<wood>_button`, `<wood>_pressure_plate`, polished blackstone variants | Flat plate and small button shapes |
| Signs | `<wood>_sign`, `<wood>_wall_sign`, `hanging_sign`, `wall_hanging_sign` | A sign plate shape on the ground and on a wall |
| Shelves | `<wood>_shelf`, `chiseled_bookshelf` | A shelf shape |
| Beds | `<colour>_bed` | A two-cell bed shape |
| Banners | `<colour>_banner`, `<colour>_wall_banner` | A hanging cloth plate |
| Candles | `<colour>_candle`, `<colour>_candle_cake`, `candle`, `candle_cake` | A small candle shape |
| Coral | `tube`, `brain`, `bubble`, `fire`, `horn` coral, each with block, fan and wall fan, alive and dead | A fan shape, plus waterlogging |
| Copper fittings | `copper_bars`, `copper_chain`, `copper_grate`, `copper_lantern`, `copper_torch` and their oxidation and waxed forms | Bars, grate and chain shapes |
| Stone and wood extras | `stonecutter`, `smithing_table`, `cartography_table`, `fletching_table`, `loom`, `grindstone`, `lectern`, `composter`, `barrel` | Already a cube in the reference; a cube row each |
| Coloured cube families | `<colour>_glazed_terracotta`, `<colour>_shulker_box` | A cube row each — **filled for 26.3-pre-1 in this change** |
| Coloured carpets | `<colour>_carpet` | The existing carpet shape — **filled for 26.3-pre-1 in this change** |

## Block states

The reference gives each block typed state properties (`facing`, `half`, `shape`, `waterlogged`,
`powered`, `age`, `axis`, `distance`, `charges`, `stage` and more) and combines them in variant lists.
This project stores one meta value per cell with `Block.MAX_STATES = 16`, so a block with more than 16
states cannot be expressed. Measured examples from this copy:

| Block state file | Lines | Why it does not fit one meta value |
| --- | --- | --- |
| `chiseled_bookshelf.json` | 799 | A slot property per shelf position |
| `copper_bulb.json` | 16 | Lit plus powered plus the oxidation family |
| `redstone_wire.json` | 104 | Power (16 values) crossed with four side connections (`none`, `side`, `up`) |
| `shelf.json` | 402 | A side chain property per shelf |

`tools/parity/read_client.py` censuses every state file and prints the number of blocks that exceed 16 and
256 states, which is the measurement the typed-state work has to start from.

## How this catalogue is produced

```
python3 tools/parity/read_client.py                        # print the gap report
python3 tools/parity/read_client.py --catalogue docs/CLIENT-CATALOG.md
python3 tools/parity/read_client.py --list-missing blocks   # just the missing block ids
```

The tool reads only names, counts and property keys. It never copies a file, and the report it writes
contains no reference content beyond the ids the project has to implement anyway.
