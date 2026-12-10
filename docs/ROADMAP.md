# Roadmap

Phases are ordered so that each one is verifiable on a device before the next begins. A phase
is not "done" because code exists: its exit criteria in `docs/VERIFICATION.md` must pass and
`docs/INVENTORY.md` must be updated in the same change.

## Phase 1 — Foundation (this repository, current)

- Gradle Android app in Java, CI build, tests scaffolded later.
- Block/item/biome/recipe registries as audited data tables.
- Noise stack, heightfield, rivers, caves, veins, vegetation, 54 biome climate table.
- Chunk store with block state metadata, world access layer, ray casting.
- Player physics, creative flight, break/place, hotbar, command dispatcher, save format.
- GLES2 renderer with a procedural atlas, exposed-face meshing, cross models, liquids.

Exit: debug APK builds in CI; a device session can generate, walk, mine, place, save, reload
and run `/stats`.

## Phase 2 — Content completion and data-driven registries

- Complete the 1.20 block list (stairs, slabs, walls, fences, doors, trapdoors, signs, banners,
  coral, copper oxidation, candles, amethyst clusters, sculk, trial chamber blocks).
- Typed block state schema replacing 4-bit meta; state property serialisation.
- Item audit against the reference list; variants (potion contents, spawn eggs, discs).
- Move registries behind a data-driven loader with JSON definitions and an audit report.
- Unit tests for registries and recipes in CI (JVM test source set).

Exit: registry audit reports 100% of the reference list with no `MISSING` entries, and tests
fail the build when a definition is malformed.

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
