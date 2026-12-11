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
| id | `26.4.1-rc-1` |
| name | 26.4.1 Release Candidate 1 |
| world (data) version | `5137` |
| resource pack format | `104.0` |
| data pack format | `129.0` |
| build time | 2026-12-10 |
| signature | `META-INF/MOJANGCS.RSA`, `net/minecraft/**` classes, `data/minecraft/**` |

This is the **pinned reference series itself**: its pack formats match the pin in `docs/RESEARCH.md`
(`104.0` / `129.0`) and its world version is one past the pinned data version `5136`. An earlier
measurement on a `26.3-pre-1` copy recorded 1288 blocks and 67 biomes; the differences below are what
26.4 added.

## Registry totals

Measured by listing the reference's own registry files. One file per entry, so the file count is the
entry count.

| Registry | Reference | Where it lives in the client |
| --- | --- | --- |
| Blocks | **1313** | `assets/minecraft/blockstates/*.json` |
| Items | **1686** | `assets/minecraft/items/*.json` |
| Biomes | **68** | `data/minecraft/worldgen/biome/*.json` |
| Recipes | **2107** | `data/minecraft/recipe/**` |
| Loot tables | **1473** | `data/minecraft/loot_table/**` |
| Block tags | **305** | `data/minecraft/tags/block/*.json` |
| Enchantments | **43** | `data/minecraft/enchantment/*.json` |

The 68th biome is `ice_caves`, which the 26.3 copy did not register: climate temperature `0.0`,
downfall `0.0`, water and fog `#14559b`, snow layers, ice crystals, icicle clusters and an ice crevasse
among its features, and a new hostile `frostbite` beside the other monsters, dropping `rotten_flesh`
(0-2) and `ice_ball` (0-3) per its entity loot table.

The client also carries 44 data directories besides blocks and items, including `advancement`,
`damage_type`, `enchantment_provider`, `instrument`, `jukebox_song`, `painting_variant`, `predicate`,
`structure`, `trim_material`, `trim_pattern`, `wolf_variant` and `worldgen`.

## Where this project stands

| Registry | Ours | Reference | State |
| --- | --- | --- | --- |
| Biomes | 68 | 68 | `DONE` for the reference set: all 68 ids are registered, and `ice_caves` now carries the reference's measured climate |
| Blocks | 792 | 1313 | `PARTIAL`: the missing 521 are listed by family below |
| Items | block items are generated per block, plus materials, food, tools and armour | 1686 | `PARTIAL` |
| Recipes | shaped and shapeless over 3x3 | 2107 | `PARTIAL` |
| Loot tables | none | 1473 | `PLANNED` |
| Enchantments | none | 43 | `PLANNED` |
| Block tags | none | 305 | `PLANNED` |

## Block families still missing

Grouped the way the reference groups them, so each row is one mesher shape away from being filled.
Counts are printed exactly by `python3 tools/parity/read_client.py --catalogue docs/CLIENT-CATALOG.md`
for the copy on the machine; the names below are the families that list contains.

| Family | Reference names | What completing it needs |
| --- | --- | --- |
| Doors | `<wood>_door`, `iron_door`, `copper_door` and its three oxidation states with waxed forms | **`PARTIAL`**: all 13 wood doors, iron and copper doors with oxidation and waxing, each two cells high with the measured 3/16 panel, placed with the facing from the player's yaw, tapped to swing and broken as a pair. The hinge side is fixed rather than left or right, and redstone does not open them yet |
| Trapdoors | `<wood>_trapdoor`, `iron_trapdoor`, `copper_trapdoor` with oxidation and waxed forms | **`PARTIAL`**: registered with the `TRAPDOOR` shape, open and closed geometry, tap to swing, and recipes. Bamboo has no planks in the registry, so bamboo trapdoors have no recipe |
| Fence gates | `<wood>_fence_gate` | **`PARTIAL`**: registered with the `FENCE_GATE` shape, a 1.5 block barrier when closed, walkable when open, tap to swing. Bamboo as for trapdoors |
| Buttons and pressure plates | `<wood>_button`, `<wood>_pressure_plate`, polished blackstone variants | **`PARTIAL`**: all 13 wood buttons, stone and polished blackstone buttons, and the wood, stone and weighted plates. A button is drawn from the reference model (5..11, 0..2, 6..10 in 16ths) and stays pressed 30 ticks for wood, 20 for stone; a plate is 1 pixel high and 1/16 inset, pressed by an entity standing on it. Ceiling buttons are not distinguished |
| Signs | `<wood>_sign`, `<wood>_wall_sign`, `hanging_sign`, `wall_hanging_sign` | A sign plate shape on the ground and on a wall |
| Shelves | `<wood>_shelf`, `chiseled_bookshelf` | A shelf shape |
| Beds | `<colour>_bed` | **`PARTIAL`**: all 16 colours, two cells with the measured mattress (3..9 pixels up over the full footprint) and two 3 pixel legs, facing and part in the meta, placed as a foot and head pair and broken as a pair. Sleeping, the occupied state and the pillow part of the head model are not implemented |
| Banners | `<colour>_banner`, `<colour>_wall_banner` | **`PARTIAL`**: all 16 colours in both forms. The reference has no model to measure here: each blockstate has a single empty variant and `block/banner` has no elements, because a banner is drawn from its block entity. The boxes are proportioned from the item's special model instead (translation `0.5, 0, 0.5`, scale `2/3`): a two pixel pole 24 pixels high with a one pixel cloth plate hanging on the side the facing names, and the wall form as the cloth alone at the edge of its cell. The measured recipe (six wool over a stick), the four facings in the meta, the loot table and the `#minecraft:banners` tag are matched; the wall form has no item, as in the reference. Patterns, pattern items and the pattern layer of the cloth are not implemented |
| Candles | `<colour>_candle`, `<colour>_candle_cake`, `candle`, `candle_cake` | **`PARTIAL`**: the plain and 16 coloured candles and candle cakes, measured box by box from the four candle templates (two pixels square, three, five or six pixels tall depending on the count and the candle's place in the group, with a one pixel flame at the top of each when lit) and from `template_cake_with_candle` (a 1..15 plate eight pixels high, one six pixel candle and its flame). The `candles=1..4` and `lit` states are in the meta, placing a candle on the same candle adds one up to four, a broken block drops one candle per candle, flint and steel lights it, a lit candle emits three light levels, and the measured recipe (a string over a honeycomb) is in the table. The coloured candles' dye recipes are not, because there are no dye items yet, and waterlogging is not modelled |
| Cake | `cake` | **`PARTIAL`**: the seven measured bite states (a plate 1..15 across, eight pixels high, whose left edge moves in by two pixels per slice), the measured recipe (three milk buckets over sugar, an egg and sugar, over three wheat), a tap eats one slice and restores two food, the seventh slice takes the block away, and a broken cake drops nothing as its empty loot table says. A candle put on a cake becomes the candle cake of its colour. Eating has no animation and no sound, and the cake is not waterlogged |
| Coral | `tube`, `brain`, `bubble`, `fire`, `horn` coral, each with block, fan and wall fan, alive and dead | A fan shape, plus waterlogging |
| Copper fittings | `copper_bars`, `copper_chain`, `copper_grate`, `copper_lantern`, `copper_torch` and their oxidation and waxed forms | **`PARTIAL`**: `iron_bars` and the copper bars — four oxidation levels, each also in a waxed form — are registered with the measured boxes (a two pixel post crossed in the middle of the cell and a two pixel arm seven pixels long toward every side that has a block to connect to), the measured recipe (six iron ingots make sixteen bars) is in the table, and they connect to solid neighbours and to each other. Not implemented: chain, grate and lantern shapes, the copper bars' own recipes, and the reference's per connection collision (a bars cell collides as the whole cell here, where the reference collides as the post and its arms) |
| Torches | `torch`, `soul_torch`, `redstone_torch`, `copper_torch` with oxidation and waxing, and the four wall forms | **`PARTIAL`**: the floor torches are registered and drawn from the measured `template_torch` post (two pixels square and ten tall, in the middle of the cell), and the copper torches exist in four oxidation levels, each also waxed. They light their surroundings at the reference's levels (14, 10, 7). Not implemented: the wall forms (`wall_torch`, `soul_wall_torch`, `redstone_wall_torch`, `copper_wall_torch`), whose reference model leans 22.5 degrees, so the box mesher needs a tilted box or plane primitive first; the unlit redstone torch state, which our redstone engine does not make; and torch collision |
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
