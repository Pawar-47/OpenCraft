# Master content inventory

This is the tracking document for complete parity work. Every category the finished game must
cover is listed here with its current state, where it lives in the code, and which roadmap
phase finishes it.

**Nothing may be marked `DONE` because it "mostly works".** `DONE` means the entry's actual
functionality, appearance, interactions and integration are implemented *and* verified by the
checks in `docs/VERIFICATION.md`.

## Reference version

Target: **Java Edition 26.4 ("Deep Freeze")**, released December 8, 2026, protocol 778, data
version 5136, resource pack format 104.0, data pack format 129.0, overworld build range
`-64..319`, 16x16 chunks, 24 sections, 20 ticks per second.

The pin is stated once here and justified, with sources, in `docs/RESEARCH.md`. Anything that
depends on the reference (block states, tags, pack formats, protocol) is checked against these
numbers, not against a remembered version.

## Status legend

| Status | Meaning |
| --- | --- |
| `DONE` | Implemented and verified against the checklist for that entry. |
| `PARTIAL` | Real implementation exists and runs, but listed sub-features are missing. |
| `PLANNED` | Not implemented. Scheduled in `docs/ROADMAP.md`. Nothing pretends otherwise. |
| `BLOCKED` | Waiting on another entry. |

Live counts of every registry are reported in game by the `/stats` command, so this document
never has to invent numbers:

```
/stats → blocks=… items=… biomes=… recipes=… chunks=…
```

Catalogue-level parity (every reference entry versus this repository) is measured by
`tools/parity/compare_catalogue.py`, and `docs/RESEARCH.md` records the reference counts that
have been verified from the wiki so far.

## 1. Biome and biome variant

State: `PARTIAL` · code: `world/gen/Biomes.java`, `world/gen/Biome.java`, `world/gen/TerrainGenerator.java`

| Entry | State | Notes |
| --- | --- | --- |
| Biome registry: 68 entries registered, all 68 of the reference (26.4) | `DONE` | `docs/CLIENT-CATALOG.md` measures the reference at 68: 56 Overworld, 5 Nether, 5 End, plus `ice_caves`, the three deep oceans and the void; the ice cave climate is measured from the reference |
| Biomes added after the old 1.20 pin: `pale_garden`, `dappled_forest` (data and climate selection), and the three deep oceans plus `the_void` (data and, for the oceans, depth selection) | `PARTIAL` | Surface selection works; their structures, mobs and sounds do not exist |
| `sulfur_caves` (26.2) and `ice_caves` (26.4) | `PARTIAL` | Registered as data with surface materials and tints; not yet selected underground because cave biome selection is phase 4 |
| Ocean, beach, forest, taiga, jungle, badlands, peaks, swamp, mushroom and cave biome data | `PARTIAL` | Present for the 1.20-era set; per-biome mob lists, structure lists, sounds and fog are phase 5-10 |
| Climate table (temperature, humidity, elevation, river) selecting biomes | `PARTIAL` | `Biomes.pick`; the reference uses multi-noise parameter lists, phase 4 |
| Rivers and frozen rivers | `PARTIAL` | Carved by a river noise, biome assigned; no bank blending yet |
| Cave biomes as underground volumes (lush, dripstone, deep dark, sulfur, ice) | `PARTIAL` | Data entries only for the first three; none selected by depth/3D noise |
| Nether and End biome generation | `PLANNED` | Data entries exist; dimension generators are phase 7 |
| Multi-noise style climate parameters, parameter blending and neighbour smoothing | `PLANNED` | Phase 4 |
| Biome-specific structure lists, mob spawn lists, ambient sound, weather behaviour | `PLANNED` | Phases 5, 6, 9 |

## 2. Block and block state

State: `PARTIAL` · code: `world/Blocks.java`, `world/Block.java`, `world/BlockBuilder.java`

| Entry | State | Notes |
| --- | --- | --- |
| Block registry with hardness, resistance, light, solid, opaque, cutout, liquid, plant, gravity, replaceable, state count, colour, texture style | `DONE` | Data table, audited at start up |
| Terrain, stone family, ore, mineral, wood, plant, nether, end, redstone, technical and 16-colour sets | `PARTIAL` | Broad first pass; the blocks still missing (coral, candles and amethyst clusters, signs and hanging signs, shelves, copper bars/chain/grate/lantern, etc.) are phase 2 |
| Stairs, slabs, fences, panes, walls and carpets as real geometry | `PARTIAL` | `BlockShape` plus shape meshing and a collision height: stairs (four facings from placement yaw), slabs (top and bottom), fences with neighbour arms, panes, walls with neighbour arms, and carpets. Stairs and walls collide as a full cell; trapdoors, fence gates, buttons, pressure plates, doors, beds, banners, wall banners, candles, candle cakes, cake, bars and torches have their own boxes, so a shape cannot be solid but invisible. A plate is pressed by an entity standing on it, a door is two cells high and swings together, a bed is two cells long and breaks as a pair, and a banner is a pole with a cloth plate. Missing: sleeping and the occupied bed state, banner patterns, and the small boxes of torches, rails, levers, wires and lanterns, which have no shape of their own yet and are therefore neither drawn nor hit |
| Per-position block state storage | `PARTIAL` | `Chunk` stores block id + 4 bit meta; typed state properties (facing, half, waterlogged, powered, age) are phase 2 |
| Block items for placeable blocks | `DONE` | Generated from the block table |
| Block entities (chests, furnaces, signs, banners, beds, beacons, conduits, lecterns, jukeboxes) | `PLANNED` | Phase 3 |
| Block update/neighbour notification, scheduled ticks, random ticks | `PARTIAL` | `Chunk.dirty` for meshing only; world tick scheduler is phase 3 |
| Explosion resistance consumers, piston movement, falling blocks | `PARTIAL` | Data present; behaviour phase 3 |

## 3. Item and item variant

State: `PARTIAL` · code: `item/Items.java`, `item/ItemStack.java`, `item/Inventory.java`

| Entry | State | Notes |
| --- | --- | --- |
| Materials, food, tools, armour families, utility, projectile, bucket and potion items | `PARTIAL` | Generated families and explicit entries; item-by-item audit vs the reference list is phase 2 |
| Stack sizes, durability, tool tier, mining speed, attack damage, food value, enchantability | `DONE` | Fields on every `Item` |
| Durability consumption, tool-tier gating of drops, cooldowns, attack timing | `PLANNED` | Phase 3 |
| Item variants (potion contents, tipped arrows, spawn eggs, music discs, banners, books) | `PLANNED` | Phase 3 |
| Inventory: 36 main slots, hotbar selection, merging, armour and off hand | `PARTIAL` | Slots and merging work; containers/UI screens are phase 3 |

## 4. Mob and entity

State: `PARTIAL` · code: `entity/MobType.java`, `entity/Mob.java`, `entity/MobManager.java`,
`render/EntityRenderer.java`

| Entry | State | Notes |
| --- | --- | --- |
| Mob registry with size, health, speed, colours, drop identity | `PARTIAL` | Fifteen kinds: pig, cow, sheep, chicken, rabbit, zombie, skeleton, spider, creeper, frostbite (measured from the reference's ice cave biome and loot table, with approximated health and speed), cod, salmon, tropical fish, squid, dolphin |
| Spawn cycle: passive on lit grass by day, hostile on dark ground at night, ring around the player, mob cap, despawn by distance | `PARTIAL` | Per-biome spawn weights and light-based rules are simplified |
| Movement: gravity, block collision, wander, hostile chase within 16 blocks, step up | `DONE` | |
| Mob models and animations | `PARTIAL` | Tinted boxes (body and head); part models, legs, head tracking and walk cycles are phase 5 |
| Combat: player attack with the held item's damage and durability, mob attack with knockback, death, respawn with lost items | `PARTIAL` | Damage, knockback, death and respawn work; critical hits, invulnerability frames, shields, armour damage reduction and experience are missing |
| Drops: block break pops an item entity, mobs drop loot, items are picked up by walking over them | `PARTIAL` | Item entities exist with gravity, a lifetime and pickup; item merging, pickup delay and inventory-full handling are missing |
| Breeding, taming, villager professions, bosses, projectiles, boats, minecarts | `PLANNED` | Phase 5 |
| The remaining mob catalogue (about 80 kinds) | `PLANNED` | Phase 5 |

## 5. Animal and creature

State: `PARTIAL`. Five passive animals (pig, cow, sheep, chicken, rabbit) exist as wandering
mobs with gravity and collision. Breeding, baby variants, drops on death, shearing, milking and
the rest of the passive catalogue are phase 5.

## 6. Plant, tree and vegetation

State: `PARTIAL` · code: `world/gen/TerrainGenerator.java`, `world/Blocks.java`

| Entry | State | Notes |
| --- | --- | --- |
| Eight tree shapes (oak, birch, spruce, jungle, acacia, dark oak, mangrove, cherry) plus cactus | `DONE` | Generated per biome chance |
| Ground cover: grass, fern, dead bush, ten flowers, mushrooms, bamboo | `DONE` | Placed during decoration |
| Crops (wheat, carrots, potatoes, beetroot, nether wart, sweet berries) as blocks | `PARTIAL` | Blocks registered; growth stages and farming are phase 3 |
| Sapling growth, bonemeal, vine/mangrove propagation, big mushroom, chorus growth | `PLANNED` | Phase 3 |
| Full 1.20 vegetation list (coral fans, kelp, seagrass, big dripleaf, spore blossom, azalea, cave vines, glow berries) | `PLANNED` | Phase 2 data, phase 4 placement |

## 7. Mineral, ore and geological formation

State: `PARTIAL` · code: `world/gen/TerrainGenerator.java`

| Entry | State | Notes |
| --- | --- | --- |
| Coal, copper, iron, gold, redstone, lapis, diamond, emerald veins with deepslate variants and y ranges | `DONE` | Random-walk veins, stone/deepslate replacement |
| Rock blobs (andesite, diorite, granite, tuff, gravel, dirt) | `DONE` | |
| Raw ore blocks, mineral blocks, ancient debris (data) | `DONE` | Nether placement is phase 7 |
| Amethyst geodes, dripstone clusters, large ore veins, cave/floor ore distribution tuned per 1.20 | `PLANNED` | Phase 4 |

## 8. Structure and naturally generated building

State: `PARTIAL` · code: `world/gen/StructureGenerator.java`

| Entry | State | Notes |
| --- | --- | --- |
| Boulders, loose rocks, ruined huts, camps and desert wells | `PARTIAL` | Placed per chunk from a seed, terrain-adaptive by column height; no loot, no jigsaw pieces, no rotation |
| Structures as data with template pieces, jigsaw placement and loot tables | `PLANNED` | Phase 6 |
| The reference structure catalogue: mineshafts, strongholds, ocean monuments, woodland mansions, pillager outposts, ancient cities, trial chambers, ruined portals, shipwrecks, ocean ruins, igloos, desert and jungle temples, witch huts, fossils, nether fortresses, bastions, end cities | `PLANNED` | Phase 6 |

## 9. Village and settlement type

State: `PLANNED` · phase 6. Required: village generator, piece templates, profession/workstation
pairing, villager housing logic, zombie villages, village type per biome.

## 10. Dimension and dimension-specific feature

State: `PARTIAL` · code: `world/World.java`, `world/gen/*`

| Entry | State | Notes |
| --- | --- | --- |
| Overworld dimension (build range, sea level, sky, day cycle) | `DONE` | |
| Nether dimension: generator, bedrock floor and ceiling, lava sea, caverns, five biomes, ores, glowstone, fire | `PARTIAL` | `world/gen/NetherGenerator.java`; no fortresses, bastions, nether mobs, lava flow or nether plants |
| Portal frames lit with flint and steel, and travel at one eighth of the distance with a safe arrival and a platform if there is no ground | `DONE` | `world/NetherPortal.java`; portal linking is a fixed division, not the reference's search for the nearest matching portal |
| Persisting the Nether | `PLANNED` | Only the Overworld is written to disk today |
| End dimension generation (main island, end cities, outer islands) | `PLANNED` | Phase 7 |
| Portal linking and coordinate scaling | `PLANNED` | Phase 7 |
| Custom dimensions via data packs | `PLANNED` | Phase 11 |

## 11. Cave and underground formation

State: `PARTIAL`

| Entry | State | Notes |
| --- | --- | --- |
| Tunnel and chamber carving from 3D noise | `DONE` | `TerrainGenerator.carveCaves` |
| Aquifer/water table handling, lava lakes, ravines, noodle caves, cave biome choice, amethyst geode placement | `PLANNED` | Phase 4 |

## 12. Terrain and environmental feature

State: `PARTIAL`

| Entry | State | Notes |
| --- | --- | --- |
| Continental/erosion/ridge heightfield, rivers, beaches, mountain peaks, sea level fill | `DONE` | Continent, erosion, ridge and a fine detail term, with a ten block land bias. The biome is chosen from the continent and ridge height without the detail term, so the fine ripple cannot change it, and the climate fields run one octave over thousands of blocks. Rivers are cut about a kilometre apart rather than every three hundred blocks, and a tree belongs to its ground column, so a canopy that crosses a chunk border is whole. The reference's multi-noise parameter lists are still not implemented: `Biomes.pick` is a temperature, humidity and height table |
| Surface rules per biome (grass, podzol, mycelium, sand, red sand, terracotta, snow, gravel, mud) | `DONE` | |
| Terrain features: lakes, waterfalls, floating islands, icebergs, frozen surface, dunes, surface fossil | `PLANNED` | Phase 4 |

## 13. Crafting and smelting recipe

State: `PARTIAL` · code: `crafting/Recipe.java`, `crafting/Recipes.java`

| Entry | State | Notes |
| --- | --- | --- |
| Shaped recipes with mirroring and offset placement, shapeless recipes, 3x3 grid matching | `DONE` | |
| Recipe data: wood conversions, tools and armour per material, storage blocks both directions, utility blocks | `PARTIAL` | First pass; full 1.20 recipe list is phase 3 |
| Crafting screen: 3x3 grid, output slot, inventory slots, tap to place, take back and craft | `PARTIAL` | `crafting/CraftingScreen.java` and the HUD panel, both laid out in the reference's own GUI pixels: a 176 by 166 panel, 18 by 18 slots with 16 by 16 items, the 3x3 grid at (30,17) with its output at (124,35) on the crafting table, the 2x2 grid at (98,18) with its output at (154,28) on the inventory screen, the four armour slots down the left edge, the off hand slot at (77,62), the three inventory rows at y 84, 102 and 120 and the hotbar at 142. The inventory screen opens from the `CRAFT` button and the crafting table screen from using a table. The player figure in the inventory's portrait area is drawn from the same box parts the world renderer uses, a block item is drawn as a small cube with a lit top left face, the armour and off hand slots show their stacks, and the active hotbar slot is marked. Missing: shift-click, dragging stacks, the recipe book, and the furnace, smoker, stonecutter and smithing screens |
| Smelting, blasting, smoking, campfire cooking, stonecutting, smithing, brewing, crafting special cases | `PLANNED` | Phase 3 |
| Recipe book, unlock conditions, recipe serialisation | `PLANNED` | Phase 3 |

## 14. Tool, weapon and armour type

State: `PARTIAL`

| Entry | State | Notes |
| --- | --- | --- |
| Six material tiers x five tool types, six armour materials x four slots, shears, flint and steel, fishing rod, bow, crossbow, trident, shield, elytra, brush, spyglass | `PARTIAL` | Data complete for the listed items; durability, mining speed application and armour points in combat are phase 3 |
| Enchantment application, anvil repair and renaming, mending | `PLANNED` | Phase 3 |

## 15. Food and consumable

State: `PARTIAL`. Data for hunger values is present (`Items.food`). Eating, saturation,
regeneration timing, side effects (poison, nausea), bowl returns and stack rules are phase 3.

## 16. Enchantment and potion

State: `PLANNED` · phase 8. Required: enchantment registry, enchanting table maths, anvil
combining, every potion and effect with durations and amplifiers, brewing stand recipes,
beacon effects, tipped arrows, lingering clouds.

## 17. Redstone component

State: `PARTIAL` · code: `world/RedstoneEngine.java`

| Entry | State | Notes |
| --- | --- | --- |
| Wire signal propagation: a connected network solved by relaxation, one level lost per wire step, sources are blocks of redstone, redstone torches, levers and pressed stone buttons | `DONE` | Networks capped at 2048 cells and 16 relaxation passes |
| Lamps that light and emit light while powered | `DONE` | The light engine reads the lamp's meta, so a lit lamp really lights the area |
| Lever toggle and button press with a one second release | `DONE` | Through tap interaction on the block |
| Repeaters, comparators, pistons, sticky pistons, observers, dispensers, droppers, hoppers, rails and minecarts | `PLANNED` | Phase 9 |
| Quasi connectivity, update order, 1 tick torch behaviour, pressure plates triggered by entities, tripwire and daylight detectors | `PLANNED` | Phase 9 |

## 18. Fluid and fluid interaction

State: `PARTIAL`. Water and lava blocks with level metadata and swimming physics exist.
Flow spread, source/destination rules, waterlogging, lava/water conversion, flow direction
state, fluid mixing and bucket placement are phase 9.

## 19. Weather and atmospheric effect

State: `PARTIAL`. `World.weather` (clear/rain/thunder), `/weather` and a deterministic weather
cycle exist. Rain/snow precipitation rendering, lightning, thunder audio, sky gradient by
biome and time, fog by biome and weather are phase 10.

## 20. Sound and gameplay event

State: `PLANNED` · phase 10. Required: sound event registry, positional audio, block break/place
sounds per material, mob sounds, ambient loops, music, UI sounds, sound categories and volume
settings. All audio must be original or appropriately licensed — no extracted game audio.

## 21. Particle and visual effect

State: `PLANNED` · phase 10. Required: particle registry, block break and dust particles,
splash, lava pop, smoke, flames, crit, enchant glyphs, explosion, portal, note, bubble.

## 22. Animation and entity behaviour

State: `PLANNED` · phase 5. Required: entity model/animation system, walk and idle animations,
head tracking, item use animations, player arm swing, block/item render models beyond cubes.

## 23. Advancement and achievement

State: `PLANNED` · phase 11. Required: advancement registry and triggers, progress storage,
advancement UI, recipe unlocks tied to advancements.

## 24. Game rule and configuration

State: `PARTIAL` · code: `world/World.java`, `command/Commands.java`

| Entry | State | Notes |
| --- | --- | --- |
| Game rule table with defaults and `/gamerule` get/set | `DONE` | 12 rules incl. daylight cycle, weather cycle, mob spawning, keep inventory, random tick speed |
| Rules actually consumed by simulation | `PARTIAL` | Daylight cycle, weather cycle, difficulty stored; the rest take effect as their systems arrive |
| Options screen: render distance, FOV, GUI scale, sound, gamma, subtitles, controls remap | `PLANNED` | Phase 12 |
| Data-driven configuration (data packs, resource packs, world presets) | `PLANNED` | Phase 11 |

## 25. Command and command-block capability

State: `PARTIAL` · code: `command/Commands.java`

| Entry | State | Notes |
| --- | --- | --- |
| `/help /seed /stats /selftest /time /weather /gamerule /tp /setblock /fill /give /clear /gamemode /fly /biome /locate /difficulty /kill /version` | `DONE` | Working dispatcher with relative `~` coordinates, fill volume limit, feedback text; `/selftest` runs the registry, empty-grid and generator determinism checks in game |
| Remaining command surface: `/execute`, `/clone`, `/data`, `/summon`, `/effect`, `/enchant`, `/particle`, `/scoreboard`, `/tag`, `/team`, `/worldborder`, `/spawnpoint`, `/setworldspawn`, `/playsound`, `/stopsound`, `/recipe`, `/advancement`, `/loot`, `/item`, `/ride`, `/spectate`, `/title`, `/bossbar`, `/forceload`, `/place`, `/random`, `/function`, `/schedule`, `/return`, `/attribute`, `/damage`, `/tick`, `/dialogue` | `PLANNED` | Phase 11 |
| Command blocks, functions, tags, selectors (`@a @p @s @e @r` with arguments) | `PLANNED` | Phase 11 |

## 26. World-generation feature

State: `PARTIAL`

| Entry | State | Notes |
| --- | --- | --- |
| Heightfield, rivers, caves, veins, vegetation, biome surface rules | `DONE` | |
| Structure generation, feature ordering by generation step, carvers vs features ordering, ore/generate features as data | `PLANNED` | Phases 4-6 |
| Seed parity: same seed produces the same terrain as the reference version | `PLANNED` (by design different) | Noise stack is original; parity of *content*, not of literal seeds is the target. This is documented, not hidden |

## 27. Multiplayer and server capability

State: `PLANNED` · phase 13. Required: LAN discovery, dedicated server, protocol,
entity/block synchronisation, chat, player skins, permissions, ops, whitelist.

## 28. Technical and extensibility feature

State: `PARTIAL`

| Entry | State | Notes |
| --- | --- | --- |
| Registry-driven content with start up audits (unique keys/ids, air first, sane states) | `DONE` | `Blocks.audit`, `Items`, `Biomes`, `Recipes` |
| Versioned save format (level header + per-chunk files, format ids) | `DONE` | `save/LevelStorage`, `Chunk.write/read` |
| Data-driven content loading from files, data pack style resources | `PLANNED` | Phase 11 |
| Debug tooling: `/stats`, hitboxes, chunk borders, time controls | `PARTIAL` | `/stats` and commands live; overlays phase 12 |
| Automated verification in CI | `PARTIAL` | APK build runs in CI; test suite phase 2 |

## Engine-level inventory

These rows cover the systems the categories above depend on.

| System | State | Notes |
| --- | --- | --- |
| Fixed 20 tick simulation loop with frame accumulator | `DONE` | `render/WorldRenderer.onDrawFrame` |
| Chunk streaming (generate budget, mesh budget, unload) | `DONE` | 3 chunk radius, 3 generate + 2 mesh per frame, and 2 evictions per frame: a changed chunk is written before it is dropped and read back from disk when the player returns.
| Block collision, gravity, jump, swim, sneak, sprint, flight | `DONE` | `entity/Player` |
| Sky light / block light engine (15 level propagation) | `PARTIAL` | `world/LightEngine.java`: sky light filled per column, block light flood filled from emitters; sideways sky bleed into cave mouths and light removal on block change are still missing |
| Ambient occlusion and smooth lighting | `PLANNED` | Phase 3 |
| Transparent render pass | `DONE` | Separate liquid mesh with blending, water alpha and underwater tint |
| Biome colour blending into vertex colours | `PARTIAL` | Foliage and water tints are per 4x4 cell per chunk; no smoothing across the border |
| HUD (crosshair, hotbar icons, health, hunger, debug overlay) | `PARTIAL` | Crosshair, hotbar with block colours, health, hunger, flight indicator and a debug text overlay (position, biome, time, mob and item counts, vertices, frame rate, heap) exist; full item icons, inventory screen, chat and menus are phase 3 |
| Text rendering and font atlas | `PARTIAL` | A built-in 3x5 bitmap font covers digits, uppercase letters and punctuation; no Unicode, no styling, no translation |
| Audio engine | `PLANNED` | Phase 10 |
| Save-on-background and level migration | `PARTIAL` | Saves on a daemon thread; evicted chunk writes still run on the render thread; atomic chunk writes and migration hooks phase 12 |

## Gaps register

Every gap above is a `PARTIAL` note or a `PLANNED` row with a phase. There is no backlog item
that is missing from this document, and no `DONE` row without a matching entry in
`docs/VERIFICATION.md`. Adding content means editing this file in the same commit as the code.
