# Roadmap

Phases are ordered so that each one is verifiable on a device before the next begins. A phase
is not "done" because code exists: its exit criteria in `docs/VERIFICATION.md` must pass and
`docs/INVENTORY.md` must be updated in the same change.

## Phase 0 — Reference pin and measurement (done)

- Pin the reference: Java Edition 26.4, protocol 778, data version 5136, pack formats 104.0/129.0.
- Record the verified reference counts and the content added after the old 1.20 pin.
- Add `tools/parity/`: fetch the reference lists from the wiki, diff them against the Java
  registries, and publish the report as a build artifact.

Exit: `docs/RESEARCH.md` states the pin with sources; `compare_catalogue.py` runs and reports a
per-category diff.

## Phase 1 — Foundation (this repository, current)

- Gradle Android app in Java, CI build, and two automated checks: engine checks on a plain JVM
  (`tools/harness/`) and an emulator run that launches the APK and collects what it prints.
- Block/item/biome/recipe registries as audited data tables.
- Noise stack, heightfield, rivers, caves, veins, vegetation, 54 biome climate table.
- Chunk store with block state metadata, world access layer, ray casting.
- Player physics, creative flight, break/place, hotbar, command dispatcher, save format.
- GLES2 renderer with a procedural atlas, exposed-face meshing, cross models, liquids.

Exit: debug APK builds in CI; a device session can generate, walk, mine, place, save, reload
and run `/stats`.

## Phase 2 — Content completion and data-driven registries

- Complete the 26.4 block list: every stairs, slab, wall, fence, fence gate, door, trapdoor,
  sign, hanging sign, button and pressure plate variant; coral, copper oxidation and waxed
  states, copper chests and golem statues, candles, amethyst clusters, sculk, sulfur and
  cinnabar sets, calcite and packed ice and snow brick sets, poplar and pale oak sets, shelves,
  cushions, leaf litter, wildflowers, bushes, firefly bushes and the rest of the 26.x additions.
- Typed block state schema replacing 4-bit meta; state properties and serialisation at data
  version 5136.
- Item audit against the reference list, including data components (`dispense_behavior`,
  `entity_data`, `dye`, equipment), spawn eggs, music discs, books and nautilus armour.
- Move registries behind a data-driven loader matching data pack format 129.0, with an audit
  report.
- Unit tests for registries and recipes in CI (JVM test source set).

Exit: the catalogue report shows 0 missing entries for blocks and items, and tests fail the
build when a definition is malformed.

## Phase 3 — Simulation depth

- Light engine (sky + block, 15 levels, propagation and removal).
- Block updates, scheduled ticks, random ticks, neighbour notification.
- Container and block entity framework: chests, furnaces, hoppers, signs, banners, beds.
- Crafting, smelting, blasting, smoking, stonecutting and smithing screens with real timing.
- Durability, tool tiers, drops dependent on tool, item entities and pickup.
- HUD: crosshair, hotbar icons, health, hunger, air, debug overlay, text/font atlas.
- Transparent pass with sorting, ambient occlusion, smooth lighting.

Exit: manual checklist for lighting, containers, crafting and HUD passes; visual regression
screenshots archived.

## Phase 4 — World generation parity

- Multi-noise climate parameters (continentalness, erosion, peaks/valleys, temperature,
  humidity, weirdness) with parameter blending.
- Cave biomes selected by depth and 3D noise; aquifers, lavafalls, ravines, noodle caves.
- Feature ordering by generation step, surface rules engine, lakes, icebergs, geodes.
- Structure *placement* stage (jigsaw hook points), biome source sampling for structures.
- Biome blending into terrain and vertex colours.

Exit: a 32x32 chunk sample region contains every intended biome family in plausible positions;
structure placement hooks are exercised.

## Phase 5 — Entities and mobs

- Entity framework: registry, dimensions, movement, collision, persistence, spawn rules,
  despawn distance, mob caps, difficulty scaling.
- AI goals: wander, look, follow, avoid water, panic, attack, breed, tame, sit, fish, raid.
- Passive, neutral, hostile, aquatic, flying, boss and utility mobs with their behaviours,
  drops and sounds hooks.
- Item entities, arrows, experience orbs, boats, minecarts, armour stands, paintings, item frames.
- Entity animation system and non-cube item/block models.

Exit: each mob is verified against a behaviour checklist (spawn, move, attack, drop, despawn)
in the test world.

## Phase 6 — Structures and villages

- Template/jigsaw structure system, structure blocks, loot tables.
- All structure types and their biome/dimension placement rules.
- Villages: pieces, professions, workstations, trading, zombie villages, raids hook.

Exit: `/locate structure` finds every structure type; generated structures match their reference
layout intent.

## Phase 7 — Dimensions

- Nether: terrain, biomes, lava sea, fortresses, bastions, portal linking and scaling.
- End: main island, obsidian pillars, dragon fight hook, outer islands, end cities.
- Custom dimensions via data.

## Phase 8 — Enchanting, brewing, effects

- Enchantment registry and table maths, anvil combining, grindstone, repair.
- Every status effect with duration/amplifier behaviour and stacking rules.
- Brewing stand recipes, potions, splash/lingering, tipped arrows, beacon effects.

## Phase 9 — Redstone and fluids

- Signal strength propagation with correct update order, wire connection shapes, torches,
  repeaters (delay, locking), comparators (compare/subtract, container reading).
- Pistons and sticky pistons with block movement and immovable rules, observers, dispensers,
  droppers, hoppers, minecart rails, tripwire, daylight detectors, note blocks, target blocks.
- Fluid flow, waterlogging, source rules, lava/water interaction, bucket behaviour.

Exit: a redstone test world of reference circuits (clock, door, elevator, sorter, hidden
staircase) behaves correctly; fluid tests pass.

## Phase 10 — Audio, particles, atmosphere

- Original or appropriately licensed sound set and a positional audio engine with categories.
- Particle system and all particle types.
- Weather rendering: rain, snow, thunder, lightning; sky gradients by time and biome; fog.

## Phase 11 — Commands, data packs, advancements

- Full command surface, selectors, scoreboards, tags, teams, functions, command blocks.
- Data pack style content loading: recipes, loot tables, advancements, dimensions.
- Advancement registry, triggers, UI and recipe unlocks.

## Phase 12 — Interface and options

- Menus: title, world select/create, pause, options, statistics, resource packs.
- Options: render distance, FOV, GUI scale, gamma, sound, subtitles, control remapping,
  touch layout editor, gamepad support.

## Phase 13 — Multiplayer

- LAN discovery, dedicated server, protocol, chunk and entity synchronisation, chat, skins,
  permissions, whitelist.

## Phase 14 — Performance and release hardening

- Section-level meshing and culling, frustum culling, greedy face merging where safe.
- Chunk generation off the render thread with a worker pool.
- Memory and battery budgets on mid-range hardware, save migration, crash reporting.
- Full parity audit: every inventory row `DONE`, every verification checklist passing.
