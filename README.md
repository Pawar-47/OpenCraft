# OpenCraft

An independent, Java-first reimplementation of the Java Edition sandbox survival game for
native Android: block world, biome and terrain generation, chunk streaming, survival physics,
a block/item/recipe catalogue and a server-style command dispatcher.

OpenCraft is **not** a port of any existing code base and contains **no** copied game assets.
Every texture is painted procedurally at runtime from each block's base colour and texture
style, and every model is generated from block definitions.

## Status: phase 1 of a phased parity plan

Reference target: **Java Edition 26.4** ("Deep Freeze", released December 8, 2026, protocol 778,
data version 5136), pinned with its sources and pack formats in `docs/RESEARCH.md`.

This repository is the foundation, not a finished game. It deliberately keeps the architecture
that a full parity build needs (registries as data, fixed tick simulation, chunk store,
commands) and it ships a runnable slice: you can walk, look, break and place blocks, generate
terrain across the full overworld biome table, save and load the world, and run commands.

What runs today:

- **World generation**: continental/erosion/ridge heightfield with rivers, 24 sections of
  build height (-64..319), caves, 14 ore/rock vein tables, and vegetation (eight tree shapes,
  flowers, grass, dead bushes, cacti).
- **Biomes**: 68 biome entries, all 68 of the reference (including `ice_caves`, the three deep oceans
  and the void; the reference's own ice cave climate and water colour are measured in
  `docs/CLIENT-CATALOG.md`). They carry their own climate, surface materials, vegetation identity and
  tints; pale garden and dappled forest are selected by the climate table, the deep oceans are selected
  by depth and temperature, while the cave biomes and the void are data only until cave biome selection
  and a void dimension exist.
- **Blocks**: a block registry with hardness, resistance, light, occlusion, liquid, plant,
  gravity and shape, plus per-position metadata in chunks. Stairs, slabs, walls, fences and panes
  are real geometry with their own collision height: 792 block entries cover the stone, wood and
  coloured sets. `docs/CLIENT-CATALOG.md` is the measured catalogue of the reference (1288 blocks)
  and the families still missing here.
- **Items**: materials, food, tools and armour families generated from material tables, and one
  block item per placeable block.
- **Crafting**: shaped (mirrored accepted) and shapeless recipes over a 3x3 grid, with the two
  container screens of the reference: `CRAFT` opens the inventory screen, with its 2x2 grid, output,
  four armour slots, off hand slot and the 27 inventory slots and hotbar, and using a crafting table
  opens the 3x3 grid with its arrow. Both are laid out in the reference's own GUI pixels (a 176 by
  166 panel, 18 by 18 slots with 16 by 16 items, the 3x3 at 30,17 with its output at 124,35 and the
  2x2 at 98,18 with its output at 154,28), tapped to place an ingredient, take it back or craft, and
  closing the screen returns the ingredients.
- **Player**: 20 tick simulation, AABB collision, gravity, jumping, swimming, sneaking,
  sprinting, creative flight, eye height.
- **Rendering**: GLES2 with a procedurally painted 512x512 atlas, exposed-face chunk meshing,
  cross models for plants, a procedural sky that follows the day/night cycle (gradient, sun, moon,
  stars), a transparent liquid pass with underwater tint, per-biome foliage and water tints,
  distance fog, day/night light level, and a HUD with crosshair, hotbar, health and hunger. The
  hotbar and the two status rows use the reference's own GUI pixels: a 182 by 22 hotbar with nine
  20 pixel slots and a 24 pixel selection frame, and ten 9 pixel hearts and ten 9 pixel hunger
  icons per row, 8 pixels apart and 39 pixels above the bottom. Text
  is drawn with a built-in 3x5 bitmap font: position, biome, time, mob and item counts, and the
  selected item's name.
- **Lighting**: sky light filled per column (15 to the first opaque block) and block light flood
  filled from emitters, so caves are dark and torches, glowstone and lava light their
  surroundings. Known gap: sky light does not yet bleed sideways into cave mouths, and there is no
  ambient occlusion.
- **Mobs**: fifteen mob kinds — pig, cow, sheep, chicken and rabbit on land, zombie, skeleton,
  spider, creeper and the ice caves' frostbite hostile, and cod, salmon, tropical fish, squid and
  dolphin as water life that
  swims in three dimensions and spawns inside a water column. Land mobs have a spawn cycle (passive
  animals on lit grass by day, hostiles on dark ground at night), a wander behaviour, hostile chase
  within 16 blocks, gravity and block collision, a mob cap and despawning by distance. Mobs draw as
  tinted boxes: part models, animations and sounds are not implemented.
- **Survival loop**: breaking a block pops an item entity that is picked up by walking over it,
  a dead mob drops its loot, a tap hits the mob in front of you (using the held item's attack
  damage and durability), hostile mobs hit back with knockback, and death respawns you at the
  spawn point with your items lost.
- **Structures**: small surface structures placed during generation — boulders in taiga and
  highlands, loose rocks in open country, ruined huts and camps in plains, and desert wells.
  Each adapts to the ground height of its own column, so a hut on a slope sits on a stepped
  foundation instead of floating. Villages, mineshafts, strongholds, monuments and the rest of the
  structure catalogue are not implemented.
- **Redstone**: wire signal propagation over a connected network, levers and stone buttons as
  sources (a button releases after one second), blocks of redstone and redstone torches, and lamps
  that light up and emit light when powered. Repeaters, comparators, pistons, observers,
  containers and quasi-connectivity are not implemented.
- **The Nether**: a roofed cave dimension with its own generator — bedrock floor and ceiling, a
  lava sea below y=32, caverns carved from 3D noise, five nether biomes, quartz, gold and ancient
  debris veins, glowstone clusters and fire. Travel works through a portal: build a frame of
  obsidian, tap it with flint and steel, stand in the portal and the player moves between the
  Overworld and the Nether at one eighth of the distance. The Nether is not saved to disk yet,
  and its mobs, fortresses and bastions are not implemented.
- **Persistence**: gzip level header plus one gzip file per chunk, versioned format. Chunks the
  player changes are written when they leave the view distance and read back when the player
  returns, so memory stays flat while exploring.
- **Commands**: `/help /seed /stats /selftest /time /weather /gamerule /tp /setblock /fill
  /give /clear /gamemode /fly /biome /locate /difficulty /kill /view /fog /probe /version`.
- **Android UI**: touch movement stick, look drag, tap to break, hold or second finger to place,
  jump/sneak/flight buttons, hotbar slot switcher, command prompt.

What is not implemented yet: structures and villages, the Nether and the End generation,
redstone signal simulation, enchanting, brewing, trading, advancements, multiplayer, audio, mob
part models and animations, per-biome spawn weights, stairs/slabs/walls/door/fence block shapes,
and the rest of the reference's block, item and mob catalogue. `docs/INVENTORY.md` tracks all of
it category by category and `docs/ROADMAP.md` says which phase each item lands in.

Nothing in this repository claims parity it does not have: incomplete systems are listed as
incomplete. `docs/RESEARCH.md` records what the reference actually contains and how the gap is
measured; `tools/parity/` turns that into a per-category report.

## Build

The project is a standard Gradle Android application written in Java.

- Android Studio: open the folder and run the `app` configuration.
- Command line: `gradle :app:assembleDebug` (Gradle 8.7, JDK 17, Android SDK 34).
- Engine checks on a plain JVM: `bash tools/harness/run.sh` compiles every engine class that
  imports no Android type and checks the registries, generation determinism, lighting, the save
  round trip and chunk eviction. It runs in CI on every push.
- Continuous integration: every push builds the debug APK on GitHub Actions and uploads it as
  the `OpenCraft-debug-apk` artifact.
- Emulator run: the `Emulator smoke test` workflow also installs that APK on an emulator, plays
  for 30 seconds and prints the process state, the app's own crash and heartbeat files,
  `dumpsys meminfo` and the crash section of logcat, with the full log and a screenshot kept as
  the `emulator-logs` artifact. A crash reported from a phone is reproduced there.

When the app stops, it says why: `Diagnostics` writes `crash.txt` for any uncaught exception and
a `state.txt` heartbeat while the render loop runs, and both are shown in a scrolling dialog on
the next launch. A failure inside the render loop is caught, reported and shown the same way
instead of taking the process down.

## Controls

| Input | Action |
| --- | --- |
| Drag on the left third | Move; the stick appears where the finger goes down |
| Drag on the right side | Look around |
| Tap on the right side | Break the targeted block |
| Hold on the right side, or second finger | Place the selected block |
| `JUMP` / `SNEAK` | Round hold buttons in the bottom right corner |
| `FLY` | Round button above `JUMP` |
| `CRAFT` | Round button above `SNEAK`: opens the inventory screen |
| `CMD` | Round button at the top right |
| `<` / slot / `>` | Round buttons at the bottom left, above the stick |
| Tap in a container screen | The reference's left click |
| Hold in a container screen | The reference's shift click: craft into the inventory, or move the stack |

## Layout

```
app/src/main/java/dev/opencraft/
  GameActivity.java        activity, touch controls, HUD, lifecycle
  world/                   block registry, chunk store, world access, ray casting
  world/gen/               noise, biome registry, terrain generator
  item/                    item registry, stacks, inventory
  crafting/                recipe model and registry
  entity/                  player physics and AABB
  render/                  atlas, shader, chunk mesher, renderer
  command/                 command dispatcher
  save/                    level persistence
docs/                      inventory, roadmap, architecture, verification
```

## Licence and assets

All code in this repository is original work. All textures, models, sounds and interface
artwork are generated or authored for this project; no game assets or source code from another
implementation are included. See `docs/ARCHITECTURE.md` for the asset policy.
