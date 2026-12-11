# Reference research: what "at par with Java Edition" means

This document fixes the reference the project measures itself against, records what was
verified and where, and states the gap between the reference catalogue and this repository.

It is a research record, not a completion claim. Nothing in it says the project is at par; it
says what at par consists of and how it will be measured.

## 1. Pinned reference version

| Field | Value | Source |
| --- | --- | --- |
| Edition | Minecraft: Java Edition | minecraft.wiki/w/Java_Edition |
| Version | **26.4** ("Deep Freeze"), a game drop | minecraft.wiki/w/Java_Edition_26.4 |
| Release date | December 8, 2026 | same page, infobox |
| Protocol version | 778 | same page, infobox |
| Data version | 5136 | same page, infobox |
| Resource pack format | 104.0 | same page, infobox |
| Data pack format | 129.0 | same page, infobox |
| Minimum Java runtime | Java SE 25 | same page, infobox |
| Next release | 27.1 | same page, footer |
| Retrieval | fetched during this work session | the page itself states "as of September 15, 2026" for the version history |

The project previously pinned "1.20.x". That pin is obsolete: the reference has moved through
1.21.x and into the 26.x series. All planning from here targets **26.4**.

The reference is pinned by version *and* by data version and pack formats, because those three
numbers are what decide whether a block state table, a data pack or a resource pack is
compatible. A parity claim without them is not checkable.

## 2. Verified content counts

| Category | Reference count | Verified how |
| --- | --- | --- |
| Biome types (Java Edition) | **67** = 56 Overworld + 5 Nether + 5 End + 1 void-only | minecraft.wiki/w/Biome, "Biome types" section, stated explicitly |
| Overworld biomes registered in this repository | 50 | `Biomes.java`, counted by name |
| Biome entries registered in this repository | 60 (50 + 5 Nether + 5 End) | `Biomes.java`, counted by name |

The biome page also names the biomes added since the old 1.20 pin, all of which are absent from
this repository:

- `pale_garden` (1.21.4, pale oak, creaking heart, eyeblossom)
- `sulfur_caves` (26.2, sulfur and cinnabar, sulfur spikes, potent sulfur, cave spiders)
- `ice_caves` (26.4, packed ice, ice crystals, icicles, crevasses, brittle ice)
- `dappled_forest` (26.3, poplar trees with red/orange/yellow leaves, red shrubs, fallen trees)

A name-level enumeration of the 56 Overworld biomes from the fetched text gives 57 candidates,
so the exact 6 missing names must come from the biome ID table rather than from prose. That is
the first job of the parity harness in section 6, not something to guess here.

## 3. Content the reference has that this repository predates

The 26.x series alone adds the following. All of it is currently missing from the code.

| Release | Blocks | Items | Mobs | World gen | Systems |
| --- | --- | --- | --- | --- | --- |
| 26.4 Deep Freeze | brittle ice, icicle, ice crystal, packed ice bricks + stairs/slab/wall, chiseled packed ice, snow bricks + stairs/slab/wall, calcite pillar/slab/stairs/wall, polished calcite + bricks and their stairs/slabs/walls, chiseled soulshale | ice ball, arrow of Freezing, potion/splash/lingering of Freezing, Frostbite spawn egg, "Flurry" music disc | Frostbite (zombie variant with melee and ranged ice ball attack, powder-snow conversion) | ice caves biome, crevasse feature | Freezing effect and `minecraft:freezing` particle; `block_sound_set` registry; `dispense_behavior` registry and `minecraft:dispense_behavior` data component; `crevasse` feature type; `below_heightmap` predicate; sky occluder shaders and `visual/has_sky_occluder` environment attribute; pathfinding block tags |
| 26.3 Wilderness Bound | poplar log/wood/planks/stairs/slab/sign/hanging sign/button/pressure plate/door/fence/fence gate/trapdoor/shelf, red/orange/yellow poplar leaves, red shrub, shelf mushroom, wool stairs and slabs, cushions | poplar boat, boat with chest | — | dappled forest biome, camps | — |
| 26.2 Chaos Cubed | cinnabar and its slab/stairs/wall/polished/brick variants, sulfur and its variants, potent sulfur, sulfur spike | bucket of sulfur cube, sulfur cube spawn egg, "Bounce" music disc | sulfur cube (archetypes incl. Cold, Fast Sliding) | sulfur caves biome, sulfur springs | sulfur cube archetype definitions with location-based effects |
| 26.1 Tiny Takeover | golden dandelion | — | — | — | — |
| 1.21.11 | — | nautilus armour (five materials), spear (seven materials), Lunge enchantment | nautilus, zombie nautilus, camel husk, parched | — | — |
| 1.21.9 | copper chests (all oxidation and waxed states), oak-to-pale-oak shelves, copper golem statues, lightning rod oxidation | copper sword/pickaxe/axe/shovel/hoe/helmet/chestplate/leggings/boots, copper nugget, copper horse armour | copper golem | — | — |

This is the concrete evidence that "phase 1 foundation" and "at par" are far apart: the
reference has three game drops and two minor releases that the code has never seen.

## 4. Structural facts that shape the architecture

These are not content items but they decide whether content can be added at all. Each one is a
system the reference has and this repository does not.

| Fact | Consequence |
| --- | --- |
| The reference is data driven: `data/` packs define recipes, loot tables, advancements, dimensions, biomes, features, tags, damage types, enchantments, jukebox songs, `block_sound_set`, `dispense_behavior`, sulfur cube archetypes | Content cannot be "finished" as static Java tables; phase 11 must load the same data pack format (129.0) |
| Item behaviour lives in data components (`minecraft:dispense_behavior`, `minecraft:entity_data`, `minecraft:dye`, equipment components) | Items need a component map, not the flat record the registry has now |
| Tags (block, item, entity type, fluid, damage type, biome, block sound set) drive mob AI, tools, pathfinding and sounds | Tags are a first-class data set, not an afterthought |
| Environment attributes (`visual/has_sky_occluder`, and the rest of the attribute set) drive sky, fog and ambience per dimension | Rendering needs an attribute provider per dimension/biome |
| The reference has 67 biomes with multi-noise parameter lists, not a temperature/humidity lookup | `Biomes.pick` must be replaced by a parameter-list evaluator |
| Mobs are the largest single content category and none exist here | Phase 5 is the single biggest work item after world generation |

## 5. Gap analysis against the acceptance criteria

| Axis | Reference | This repository | Gap |
| --- | --- | --- | --- |
| Blocks | Full 26.4 list incl. every stairs/slab/wall/door/fence/sign variant of every material | ~320 prototypes, no stairs/slabs/walls/doors/fences/signs, no copper family, no 26.x sets | Large; mostly data volume plus a shape/model system |
| Block states | Typed state schema (facing, half, shape, waterlogged, powered, age, axis, distance, charges...) with 5136 data version | 4 bit meta per position | Architectural, must be replaced before variants are meaningful |
| Items | Full item list, components, equipment, spawn eggs, discs, books | ~490, no components, no spawn eggs, no discs | Large |
| Mobs | Every mob with AI goals, spawning, drops, sounds, animations | None | Very large |
| Biomes | 67 with multi-noise parameters, per-biome mob lists, structures, sounds, fog | 60 with a climate lookup | Medium data, large generation work |
| Structures | Every structure type with jigsaw/template placement and loot | None | Very large |
| Dimensions | Overworld, Nether, End, plus data-driven dimensions; hint of a Sith/Sift dimension for 26.x | Overworld only | Large |
| Enchantments | Full enchantment set incl. Lunge, with anvil/table mechanics | None | Large |
| Effects | Full effect set incl. Freezing | None | Medium |
| Advancements | Full tree incl. "What Goes Around Comes Around" | None | Medium |
| Commands | Full command surface with selectors, execute, data, scoreboard, functions | 19 commands | Large |
| Redstone | Full signal simulation with update order | Data only | Large |
| Sounds/particles | Full registries incl. `block_sound_set` and `minecraft:freezing` | None | Large, and needs an asset policy |
| HUD/UI | Full interface, menus, options, subtitle system | Buttons and a hotbar slot label | Large |
| Multiplayer | Protocol 778, LAN, Realms | None | Very large |
| Verification | — | CI compile + `/selftest` | Needs per-item checks |

## 6. How parity will be measured

Three layers, in order of trust:

1. **Catalogue comparison (machine).** `tools/parity/` fetches the reference lists from the wiki
   API and compares them with the Java registries, producing a per-category report of matched,
   missing and extra entries. This is the only acceptable way to answer "is every block there?".
2. **Behavioural checks (machine, in game).** `/selftest` extended with per-system cases: block
   state round trip, recipe matching, redstone truth tables, mob spawn rules, save round trip,
   determinism.
3. **Manual checklists** per system, as in `docs/VERIFICATION.md`.

A row in `docs/INVENTORY.md` moves to `DONE` only when layers 1 and 2 cover it and layer 3 has
been run for it.

## 6b. Measured from a local reference client

A copy of the reference client can be placed in `client/` on the machine doing the work. It is
Mojang's proprietary build, so `.gitignore` keeps it out of this repository, nothing from it is copied
or packaged, and it is only read for the names and counts the reference registers. `docs/CLIENT-CATALOG.md`
records the measurement and `tools/parity/read_client.py` reproduces it from the folder.

The copy that was measured is **26.4.1-rc-1** (world version `5137`, resource pack `104.0`, data pack
`129.0`, build time 2026-12-10) — the pinned series itself, and its pack formats match the pin exactly.
Measured, from the registry files themselves: **1313 blocks**, **1686 items**, **68 biomes**, **2107
recipes**, **1473 loot tables**, **305 block tags** and **43 enchantments**.

Two corrections came out of that measurement. The reference's biome registry has **68** entries, and
`ice_caves` is one of them: an earlier measurement on a `26.3-pre-1` copy had found no ice cave biome,
so the type had been recorded here as this project's own addition. Its real climate is measured now
(temperature `0.0`, downfall `0.0`, water and fog `#14559b`, snow layers and ice crystals as features),
and its new hostile `frostbite` is registered with the loot table it drops (`rotten_flesh`,
`ice_ball`); its health, size and speed are approximations until its entity definition is measured.

The block list is one file per block, so its names are exact where the wiki extraction was
over-inclusive (247) or under-extracted. That makes the missing block ids a concrete work queue, grouped
by geometry family: doors, trapdoors, fence gates, buttons, pressure plates, signs, hanging signs,
shelves, beds, banners, candles, coral fans, the copper fittings and the coloured cube families. The
coloured carpets, glazed terracotta and shulker boxes are filled in this change.

A family's model file can also hold no geometry at all, and banners are the first one measured that
way. In 26.4.1-rc-1 each `<colour>_banner` and `<colour>_wall_banner` blockstate has a single empty
variant (`""`) and points at `block/banner`, whose model is `{ "textures": { "particle":
"block/oak_planks" } }` with no `elements` key: a banner is drawn from its block entity, so the
reference has no model for either form to measure. What it does have is the item's special model
(`items/<colour>_banner.json`: base `item/template_banner`, translation `0.5, 0, 0.5`, scale
`0.6666667, -0.6666667, -0.6666667`), which is where the one and a half block height and the two
thirds scale of the standing boxes come from. The recipe is measured (`###` / `###` / ` | `, six wool
of the colour over a stick), the loot table drops the block itself and copies its block entity
components, and both forms are in the `#minecraft:banners` block tag (32 entries). The wall form has
no item, as in the reference.

Candles are measured and ready for the next change, so the boxes are recorded here: `blockstates/candle.json`
has `candles=1..4` crossed with `lit=false/true`, eight variants, and four templates hold the boxes in
16ths — one candle `[7,0,7]..[9,6,9]`; two `[5,0,7]..[7,5,9]` and `[9,0,6]..[11,6,8]`; three
`[7,0,9]..[9,3,11]`, `[5,0,7]..[7,5,9]` and `[8,0,6]..[10,6,8]`; four `[6,0,8]..[8,3,10]`,
`[9,0,8]..[11,5,10]`, `[5,0,5]..[7,5,7]` and `[8,0,5]..[10,6,7]`, each with a one pixel flame element
standing at its own top (a flame is a rotated, zero thickness element, so one small box stands for it).
A candle cake is `template_cake_with_candle`: the cake plate `[1,0,1]..[15,8,15]`, one candle
`[7,8,7]..[9,14,9]` and the flame at `14..15`.

The torch is measured the same way, and it changed in this version: `blockstates/torch.json` has a
single `""` variant, so the attachment is no longer a block state property, and the geometry is in
two templates. Standing, the post is `[7,0,7]..[9,10,9]` (2×10×2 pixels). On a wall the post is
`[-1,3.5,7]..[1,13.5,9]`, rotated `-22.5` degrees about `z` at origin `(0,3.5,8)`, so it leans
against the wall; the mesher draws axis aligned boxes only, so that lean is the one thing it cannot
reproduce as it stands.

The cake is measured for the slice after candles: `blockstates/cake.json` has `bites=0..6`, seven
states, and every slice model is the same plate with its left edge moved in by two pixels per bite,
so bites `n` is `[1+2n, 0, 1]..[15, 8, 15]` (the plate is 8 pixels high and inset one pixel on all
four sides when whole). Its loot table is empty, so a broken cake drops nothing, and the recipe is
three milk buckets over two sugar around an egg (`#minecraft:eggs`) over three wheat. A candle cake
has no bites at all: its blockstate is `lit=false/true` only.

Coral fans are the first family measured that the box mesher cannot draw as it stands. A floor fan
(`coral_fan.json`) is four elements without thickness, each tilted 22.5 degrees: two rays crossing on
the ground plane and two crossing on the vertical plane, so it is a pair of crossed planes rather than a
box. The wall fan (`coral_wall_fan.json`) is two crossed planes tilted 22.5 degrees about `x` at
`(8,8,14)`, hanging from the wall. Drawing them needs a plane primitive with a two sided quad in the
mesher; approximating them with boxes would show as solid wedges, so the family waits for that.

## 7. Deliberate deviations, recorded

- **Seed parity is not a goal.** The reference generates from its own noise stack; reproducing
  literal seeds byte for byte is not implied by "content parity" and would require reimplementing
  its exact noise constants. Terrain *character* and *content* parity are the goals. This is a
  documented decision, not an omission.
- **Assets are original.** Textures, models, sounds and interface art must be generated or
  licensed. "At par" means the same content and behaviour, not copied files.
- **`ice_caves` was ours, and then it was not.** A first measurement on a `26.3-pre-1` copy found no
  ice cave biome in the reference, so the type had been recorded as this project's own addition. The
  26.4 copy does register it, with its own climate and its own hostile, so it is now a measured
  reference biome and the deviation note is withdrawn.
- **Desktop-free.** Controls, UI scale and options are adapted to touch, as required; that is a
  platform translation, not a scope reduction.

## 9. Harness status

`tools/parity/` runs in the `Catalogue parity` workflow and publishes a per-category report as
the `catalogue-parity-report` artifact. First measured run:

| Category | Extracted reference entries | Status |
| --- | --- | --- |
| biomes | 195 | advisory: the verified reference count is 67, so extraction is over-inclusive |
| blocks | 247 | under-extracted: the block list is transcluded on the article page |
| items | 1911 | over-extracted: item links appear in several prose and table shapes |
| mobs | 29 | under-extracted |
| structures | 169 | needs the structure list page |
| effects | 107 | needs the effect table |
| enchantments | 104 | needs the enchantment table |
| commands | 44 | plausible, needs the command index page |
| gamerules | 75 | needs the game rule table |

The report flags any category whose extracted count disagrees with a verified one, so a number
from this table is never mistaken for a measurement. Replacing link extraction with the wiki's
dedicated list and ID tables is the first task of phase 2, and it is what turns this report from
advisory into a parity gate.

## 10. Sources

- Version, protocol, data version, pack formats, release date: <https://minecraft.wiki/w/Java_Edition_26.4>
- Version list and 26.x/1.21.x additions: <https://minecraft.wiki/w/Java_Edition_version_history>
- Biome count and biome catalogue: <https://minecraft.wiki/w/Biome>
- Block catalogue: <https://minecraft.wiki/w/Block>
- 26.4 additions and changes: <https://minecraft.wiki/w/Java_Edition_26.4>

Pages not yet read, required for the remaining counts: `Item`, `Mob`, `Structure`, `Enchantment`,
`Effect`, `Advancement`, `Commands`, `Particle`, `Sound`, `Game_rule`, `Data_values`,
`Pack_format`, `Tag_(Java_Edition)`, `Data_component_format`, `Environment_attribute`.
