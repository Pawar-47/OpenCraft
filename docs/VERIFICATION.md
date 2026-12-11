# Verification

A feature is complete only when it has been verified. This file defines what verification means
for each kind of feature and lists the checks that exist today.

## Automated checks

| Check | Where | What it proves |
| --- | --- | --- |
| Debug APK builds | GitHub Actions `Android CI`, `gradle :app:assembleDebug` | The whole source tree compiles against the Android SDK, so no file is stale or unreferenced-but-broken |
| APK artifact uploaded | Same workflow | The build produced an installable artifact |
| Block registry audit | `Blocks.audit()` on start up | Unique keys and ids, `air` is id 0, id order matches declaration order, state counts in range, transparent solids declare cutout |
| Item registry | Built when `Items` initialises | Tool and armour families are generated from material rows, so a family cannot be missing a member; block items are generated from blocks |
| APK runs on an emulator | `Emulator smoke test` workflow | Builds the APK, installs it, launches it, plays 45 s, then prints the process state, the app's `state.txt` heartbeat, its `crash.txt`, `dumpsys meminfo`, the crash section of logcat, and keeps the log and a screenshot as artifacts |
| Engine checks on a plain JVM | `Android CI`, `tools/harness/` | Compiles every engine class that imports no Android type and runs `EngineChecks`: registry audit and counts, every mob drop and recipe result resolving to a real item, generation determinism from the same seed, water in a coastal area, sky and torch light, the save round trip, and an eviction that must keep an edited block. **Ran and caught a real defect on its first run**: `MobType.ZOMBIE` drops `rotten_flesh`, which no item provided, so killing a zombie dropped nothing; the item was added (`89df76f`) and the checks pass |
| Recipe registry | `Recipes` initialises on start up; `GameActivity` fails if empty | Every recipe references an item that exists (`Recipes.item()` throws on unknown keys) |
| Live registry counts | `/stats` in game | Reports block, item, biome, recipe and chunk counts from the running process |
| GLSL validation | `android.yml`, `tools/parity/extract_shaders.py` | Extracts every `VERTEX_SOURCE` and `FRAGMENT_SOURCE` and compiles it as GLSL ES 1.00 with `glslangValidator`, so a shader error fails the push instead of the app |
| Catalogue parity report | `Catalogue parity` workflow, `tools/parity/` | Per-category matched, missing and extra entries against the reference pinned in `docs/RESEARCH.md`; uploaded as `catalogue-parity-report` |
| Live self test | `/selftest` in game | Runs the block audit, asserts the registries are non-empty, asserts an empty crafting grid crafts nothing, and regenerates the same chunk twice from the same seed to prove generation is deterministic. Reports `failures=N`, which must be `0` |

Partly automated: the engine checks in `tools/harness/` run the real generator, light engine, save
format, registries and mob table on a plain JVM in CI. Still missing: a JUnit source set wired
into Gradle (the checks are a `main` with an exit code), and any coverage of the renderer, the
shaders beyond compilation, the touch controls and the Android shell, which only the emulator run
touches and only for "it launched and stayed alive".

## Manual checklists

### World generation

- [ ] New world spawns on solid ground, not in water or inside a block.
- [ ] Walking 200 blocks in one direction generates terrain without holes at chunk borders.
- [ ] Ocean, beach, plains, forest, taiga, desert, savanna, jungle, badlands, swamp, peaks and
      a snowy biome all appear within a reasonable exploration distance.
- [ ] Caves open to the surface somewhere and do not flood the world.
- [ ] Ore veins appear in their intended depth bands.
- [ ] Trees match their biome (spruce conical, acacia slanted, jungle tall, cactus in desert).
- [ ] Rivers form connected valleys.
- [ ] Two biomes with different surface blocks are reachable within a short walk of spawn.

### Rendering

- [ ] The horizon sits level and the ground is below the crosshair: dragging up looks up, not down.
- [ ] Sky, sun, moon, stars, fog and biome tints are visible and do not flicker.
- [ ] Water is translucent from above and tints the view from underwater.

### Entities

- [ ] Land mobs wander, hostiles chase and hit, and a killed mob drops its item.
- [ ] Fish and squid appear in nearby water and swim rather than sink or hover on land.

### Blocks and interaction

- [ ] Breaking a block removes it, drops the matching item and updates the hotbar.
- [ ] Placing a block puts it against the aimed face, not inside the player.
- [ ] Unbreakable blocks (bedrock, portal frames, end portal) refuse to break.
- [ ] Plants render as cross models and do not cull their neighbours.
- [ ] Water surfaces render at the surface level and do not render internal faces.
- [ ] Re-entering a chunk after leaving shows the edited blocks, not regenerated terrain.

### Player and physics

- [ ] Gravity, jumping and landing behave consistently at 20 ticks per second.
- [ ] Walking into a wall slides instead of stopping dead or clipping through.
- [ ] Sneaking reduces speed; sprinting increases it; both end when the input ends.
- [ ] Swimming rises while holding jump and sinks slowly otherwise.
- [ ] Flight toggles with the `FLY` button and moves vertically with jump/sneak.

### Persistence

- [ ] Break a distinctive pattern of blocks, background the app, reopen it: the pattern is intact.
- [ ] Player position, yaw, pitch, health, food, flight state and inventory survive a restart.
- [ ] A stack saved with item keys reloads as the same item after items are registered in the table.
- [ ] The level seed survives a restart (`/seed` before and after).
- [ ] A corrupt or truncated chunk file is skipped without losing the rest of the level.

### Commands

- [ ] `/help` lists every implemented command.
- [ ] `/time set night` changes the sky state, `/time query` reports it.
- [ ] `/setblock` and `/fill` change the world visibly; `/fill` refuses oversized volumes.
- [ ] `/give` adds the item and the hotbar label updates.
- [ ] `/tp` with `~` coordinates is relative, without is absolute.
- [ ] `/biome` and `/locate biome` report the generator's real answer.
- [ ] `/gamerule doDaylightCycle false` freezes the clock.

### Controls and interface

- [ ] Left side drag moves, right side drag looks, both at the same time with two fingers.
- [ ] Tap breaks, hold or second finger places; neither fires while dragging.
- [ ] Hotbar switcher cycles slots and shows the selected item name.
- [ ] Command prompt opens, runs a command and shows feedback.

### Performance and stability

- [ ] A 10 minute session on a mid-range device stays playable while generating new chunks.
- [ ] No crash when flying to the build limits or to the world border.
- [ ] No crash when backgrounding while a save is in progress.
- [ ] Memory stays flat while exploring (meshes are dropped beyond the view radius).

## Verification log

| Check | Result |
| --- | --- |
| `gradle :app:assembleDebug` on commit `865f38a` | **Failed**: `Blocks.java:69` and `:71`, `cannot find symbol` (`Block0.replaceable()`). Fixed in `1589313`. |
| `gradle :app:assembleDebug` on commit `1589313` | **Passed** in 1m 01s; debug APK produced. |
| `gradle :app:assembleDebug` on commit `711e846` | **Passed** in 42s; debug APK produced. |
| First CI run `79ee06e` | Failed before compiling: Maven Central answered HTTP 429. A mirror and retry were added, not a code change. |
| `Catalogue parity` on `6c4cf3d` | **Passed**: fetched the wiki lists, wrote the per-category report and uploaded it as `catalogue-parity-report`. Extraction is advisory for biomes (195 extracted against the verified 67), and the report says so. |
| Playability pass `723d3c9` | **Compiled** (52s). Not yet run on a device: sky, day/night, sun, moon, stars, water transparency, underwater tint, biome tints, fog and HUD are unverified on hardware. The on-device report before this pass was one to two chunks drawn and heavy stutter. This row's earlier explanation (a hash map lookup per neighbour face plus generation in player collision) was superseded by the `df5291b` and `587c88d` rows. |
| Grey screen report (`1094579`) | **Root cause**: the app loaded a world saved before the block registry grew, so stored block ids meant different blocks and the player could sit inside solid rock. Every surrounding face is culled, which shows the inside of stone as a flat grey wall with the sky in the gaps, and the sun disc's threshold was below `mediump` precision, which made it flicker. Fixed by rejecting stale worlds (level and chunk format 2), placing the player on the highest solid block, lifting the camera out of blocks, and computing the sun and moon disc by angular radius. |
| Sky band report (`8a155ed`) | **Root cause**: the moon disc reused the sun's tangent basis, so instead of a disc it painted the whole great circle perpendicular to the sun — the solid grey circle with black matter in the middle reported from the device. The moon now builds its own basis and a reference axis is chosen so the cross product cannot degenerate when the sun is at the zenith. |
| Sky shader failure (`8e5b6f8`) | **Root cause**: the moon-basis patch replaced the line that declared `vec3 sunDir = normalize(uSunDir);`, so every use of `sunDir`, `sunRight`, `sunFacing`, `sunDisc` and the moon values was undeclared and the sky program could not compile. The renderer's surface-creation guard turned that into the "sky shader compile failed" message instead of a crash. Fixed by restoring the declaration, and `tools/parity/extract_shaders.py` now compiles all six shader sources in CI (`6 shaders extracted and all compiled`). |
| View inversion report (`49ff0c0`) | **Root cause**: the view matrix rotated by `+yaw` and `+pitch`, while the movement and the sky basis use the opposite signs, so the rendered world was turned 180 degrees in yaw and pitched the wrong way — the world looked upside down and the controls looked inverted. The view is now built with `setLookAtM` from the same forward vector as movement and the sky. Also in this change: water life (cod, salmon, tropical fish, squid, dolphin) that swims in three dimensions and spawns in water columns, a closer biome climate scale so neighbouring biomes differ within a short walk, and an inventory section that stores item keys instead of registration indices — item ids are positional, so inserting `ink_sac` mid-table would otherwise have turned a saved sword into a different item. The older id-based section is still read. Build: **passed**; on-device: **to confirm**. |
| Crash after 5-10 s (user report) | **Measured, leading cause identified, fix in but not yet confirmed on the phone.** The emulator run (`a8868f8`) kept the app alive and reported: `stage=idle frames=382 chunks=81 meshes=49 verts=2796492 mobs=20 items=0`, Java heap 65 MB of a 576 MB cap, native heap 127 MB, no exception. 2.8 million vertices at 40 bytes is 112 MB of vertex data, and before the fix every mesh existed twice — once as a client-side direct buffer and again inside the driver — so the process was holding roughly 220 MB of geometry on top of 39 MB of chunk arrays. That is the most likely reason a phone killed the process a few seconds after the terrain appeared, while the emulator with its 576 MB cap did not. Meshes are now vertex buffer objects uploaded through one shared staging buffer, with buffers released on rebuild and eviction; chunk eviction, the shared light queue, `android:largeHeap` and atomic saves came with it. The build also records its own evidence (`crash.txt`, two-second `state.txt` heartbeat, both shown in a dialog on the next launch) and the HUD shows `FPS` and `HEAP`. **On-device: to confirm.** Still heavy at 112 MB of vertex data, so the next step is a packed vertex format (position, light and tint as bytes or shorts), which is about a three times reduction. |
| Reference measured from a local client | `tools/parity/read_client.py`, `docs/CLIENT-CATALOG.md` | Counts the reference's own registry files without copying them. The copy now in place is **26.4.1-rc-1**, the pinned series, with the pin's pack formats (`104.0` / `129.0`): 1313 blocks, 1686 items, 68 biomes, 2107 recipes, 1473 loot tables, 305 block tags and 43 enchantments. It diffs the names against `Blocks.java`, `Items.java` and `Biomes.java` and prints the missing ids per registry and per block family. Two corrections came from it: the biome registry is 68, and `ice_caves` is a reference biome (the earlier 26.3-pre-1 copy had none, so the type had been recorded as ours), with its climate measured; and the ice caves gained their hostile `frostbite`, whose drops come from the entity loot table. Run only where a client copy exists; CI does not have one. |
| Device report: HUD, sky, textures, water, mobs (`f1eabe9`) | **Six reported faults, each traced to its cause and changed.** The red and brown lines at the bottom were the health and hunger bars, now ten hearts and ten hunger icons. The grey-to-black void around the world when looking down was the sky shader darkening below the horizon, removed, and the sun and moon divided the angular distance by a near-zero facing, which drew discs away from the sun; they now divide only inside a hemisphere and stay above the horizon. Fog tinted distant terrain, so it is off by default (`/fog` turns it on) and its range starts at the visible edge. The flat-looking textures were a six percent shade range with a pattern every eighth pixel; every style now has a real pattern and a wider range. Underwater gets a full-screen water tint in the HUD pass, and water life is drawn with an oriented body, tail and fins instead of one box. The crafting screen now uses the reference's click model on a 36-slot inventory. Build: see the row for this commit; on-device: **not yet confirmed**. |
| Audit validation (`587c88d`) | **Validated against this source and fixed**: `World.chunk()` published a chunk before generating it; `getBlock()` and `raycast()` generated terrain; a border edit did not mark the neighbour's mesh; the river noise was sampled up to three times per column; the Nether patch noise was sampled for every Y level; and the camera used the discrete 20 Hz position. **Docs corrected**: the earlier note blaming player collision for chunk generation was wrong for this source — `Player.collides` uses loaded-only `getBlockId`, and the implicit generation was in `World.getBlock` and `raycast`. **Not yet fixed** and scheduled: Stage 1 game-thread ownership, Stage 3 worker generation/lighting/meshing, Stage 4 chunk manifest and unloading, Stage 5 frustum culling and section counts, Stage 6 entity culling and model caching. Build: **passed**. On-device: **not run**. |
| Missing world (`df5291b`) | **Root cause**: `ChunkMeshBuilder.Mesh.draw` and `EntityRenderer.flush` set the five `glVertexAttribPointer` bindings and drew without ever calling `glEnableVertexAttribArray`. A pointer binding does not feed a draw, so the terrain and every entity submitted no vertex data, while the sky and HUD — which enable their own attributes explicitly — rendered correctly. Both paths now enable the five arrays before the draw and disable them after; `ShaderProgram` fails with the attribute's name when a location is negative. Build: **passed**. On-device verification: **not run** — the checklist below is what has to be confirmed on hardware. |
| Device checklist (`/selftest`, world generation, persistence, commands) | **Not yet run.** No device was available while building this phase, so these rows stay unverified. |
| Crafting screen clicks (`bf17165`) | **The reference's click and shift click.** A click picks a stack up, places it, merges it or takes half of it; the output takes the crafted stack onto the cursor only, and does nothing when the cursor holds a different item, which was a bug before (it pushed the result into the inventory). A held tap in a container screen is the shift click: on the output it crafts into the inventory until the recipe no longer matches or the inventory is full, on a grid slot it returns the stack, and on a hotbar or inventory slot it moves the stack to the other of the two, merging into matching stacks first. Engine checks cover all three. Build and on-device: **to confirm in CI**. Dragging stacks and the recipe book are not implemented. |
| HUD status rows and render distance (`03734a9`) | **Both reported faults traced to their cause and fixed.** The hearts and hunger icons were drawn at twice their size: the shape helpers take a half size and were handed the 9 pixel icon size, so each icon spanned 18 pixels of an 8 pixel step and the ten of them ran together into one band; they now take half of it, hearts sit on the right of the hotbar and hunger on the left as asked, and the experience bar is new: a 182 by 5 pixel bar directly above the hotbar, dark with the filled part in green and a notch per tenth of the level, fed by `Player.experienceProgress` and one point per block broken. The render distance was hard coded to 3 chunks and the fog was a fixed 44 to 62 blocks, so the world faded out at 62 however many chunks were loaded; the distance is now `World.viewChunks`, 1 to 64, set by `/view <n>` and clamped, and the fog follows it (end = distance x 16 - 4, start 24 blocks before that). The container panel now takes 98 percent of the screen height instead of 92, so every slot is larger to touch. **Not yet done**: a settings screen for the render distance (only the command sets it), stack dragging, and real 3D item models — items still draw as shaded cubes from the block colour, not as the reference's item sprites. Build and on-device: **to confirm in CI**; the emulator run is the only check that can confirm the frame rate at higher distances. |
| Missing HUD import (`5642ec9`) | **CI failed and the cause was a missing import.** `GameActivity` writes the HUD's stick fields but did not import `dev.opencraft.render.HudRenderer`, so `:app:compileDebugJavaWithJavac` failed with `cannot find symbol` on the stick lines and the emulator job failed with it. Fixed with the import alone; nothing else changed. This is why the engine checks pass while an APK build can still fail: the HUD is an Android class, so the plain JVM harness never compiles it. Build and on-device: **to confirm in CI**. |
| Hotbar and status rows (`f107716`) | **Laid out at the reference's own GUI pixels.** The hotbar is a 182 by 22 panel at the bottom centre with nine 20 pixel slots holding 16 pixel items and a 24 pixel white selection frame drawn around the active slot. Health and hunger are ten 9 pixel icons per row, 8 pixels apart, with the rows centred 39 pixels above the bottom; hearts draw full, half and empty, and both rows read from the player's health and food. Not implemented: the armour row above the hearts, the air bubbles, the experience bar, and the damage blink. Build and on-device: **to confirm in CI**. |
| Touch controls (`4af32a8`) | **Redesigned as round buttons and a stick.** Every control is a translucent round button with a white ring: `JUMP` (76dp) in the bottom right corner, `SNEAK` beside it, `FLY` and `CRAFT` above them, `CMD` at the top right, and the slot buttons at the bottom left. The movement stick is drawn where the finger goes down, with a lighter knob that follows the finger and is clamped to the ring, which is what the reference's touch interface shows. The controls are still Android views over the surface, not part of the HUD pass, so a screenshot is the only check: on-device **not run**. |
| Armour, off hand and active slot (`ca3596f`) | **Shown as the reference shows them.** The four armour slots and the off hand slot now draw their stacks, and the active hotbar slot carries the light overlay the reference draws on it, both in the inventory screen and on the crafting table. Build and on-device: **to confirm in CI**. |
| Player figure and item icons (`fb097b3`) | **Drawn in the reference's portrait area.** The inventory screen's 50 by 50 area now holds a player figure built from the same box parts the world renderer uses (head with a hair band, body, two arms and two legs, in GUI pixels), and a block item is drawn as a small cube with a lit top left face and a shaded bottom right one instead of a flat square. Not implemented: the contents of the armour and off hand slots, shift-click, dragging stacks and the recipe book. Build and on-device: **to confirm in CI**. |
| Inventory and crafting screens (`ae76529`) | **Laid out in the reference's own GUI pixels.** A 176 by 166 panel of #C6C6C6 with a white top left bevel and a dark bottom right one, 18 by 18 slots holding a 16 by 16 item, and a slot frame of #8B8B8B with a #373737 top left edge and a white bottom right one, all drawn from one layout table that the click and the hit test use too. The coordinates are the reference's: the crafting table's 3x3 grid at (30,17) with its output at (124,35), its label and its arrow; the inventory's 2x2 grid at (98,18) with its output at (154,28), the four armour slots at (8,8), (8,26), (8,44) and (8,62), the off hand slot at (77,62) and the player model area at (26,8); and both screens carry the three inventory rows at y 84, 102 and 120 and the hotbar at 142, with the reference's four pixel gap before it. `CRAFT` opens the inventory screen and using a crafting table opens the 3x3 screen. The engine checks assert every one of those coordinates; their first run **failed and found the missing gap**, the hotbar having been placed 18 pixels under the third row instead of 22. Not implemented: the player model inside the inventory, the contents of the armour and off hand slots, shift-click, dragging stacks and the recipe book. Build: **to confirm in CI**; on-device: **not run**. |
| Bars (`bd30e0b`) | **Added.** `iron_bars` and the copper bars — four oxidation levels, each also waxed — with the measured post and arm boxes (a two pixel post crossed in the middle of the cell, a two pixel arm seven pixels long toward every side that has a block to connect to), arms taken from the neighbours as the fence and wall arms are, and the measured recipe (six iron ingots make sixteen bars). Engine checks cover the registered family and its items. Recorded gaps: bars collide as the whole cell (the reference collides as the post and arms), the copper bars have no recipe of their own, and the reference's per connection cap models are not drawn. Build and on-device: **to confirm in CI**. |
| Cake (`4c336d9`) | **Added.** The `cake` block with the seven measured bite states, its measured recipe, and the reference's behaviour around it: a tap eats a slice and restores two food, the seventh slice takes the block away, a broken cake drops nothing because its loot table is empty, and a candle put on a cake becomes the candle cake of that colour. Engine checks cover the whole plate and the last slice, the bite states and the recipe. Build and on-device: **to confirm in CI**. |
| Candles (`c3be546`) | **Added.** The plain candle, the 16 coloured candles and the 16 coloured candle cakes, measured box by box from the four candle templates and from `template_cake_with_candle`: one candle is a two by six pixel post, a block of two, three or four candles uses the measured 3, 5, 5 and 6 pixel heights, and a lit candle draws a one pixel flame at the top of each of its candles. Placing a candle against the same candle adds one up to four, breaking drops one candle per candle as its loot table does, flint and steel lights it, and a lit candle emits three light levels through `LightEngine`, which already switched on the lamp's meta. The measured recipe (a string over a honeycomb) is in the table; the dye recipes are not, because there are no dye items yet. `BlockGeometry.MAX_BOXES` is now 8, since four candles and four flames are exactly eight boxes. Engine checks cover the one, four and lit box counts, the cake plate and its collision, and the recipe. Build and on-device: **to confirm in CI**. |
| Sky discs, stars and precision (`5fca7ed`) | **Three sky faults changed at their cause.** The sun and moon were switched off by a hard test on the view direction (`d.y > -0.02`), so a disc was cut along a straight line and popped as the camera crossed it; they now fade over the last six degrees above the horizon with `smoothstep(-0.06, 0.04, d.y)`. The stars were gated by the same hard test at `d.y > 0`; they fade with `smoothstep(0.0, 0.08, d.y)` and their brightness is multiplied by it. The star hash was `fract(sin(dot(cell, vec3(12.9898, 78.233, 37.719))) * 43758.5453)` over a cell grid of 240, so `sin` was handed an argument in the tens of thousands and every bit below the cell size was lost, which is why the same sky drew a different field on different GPUs: the hash now mixes fractions and never exceeds 64, so `mediump` and `highp` agree. The fragment shader asks for `highp` inside `#ifdef GL_FRAGMENT_PRECISION_HIGH` and keeps `mediump` otherwise, instead of `mediump` only, which had been the earlier choice after a GPU refused the qualifier. Build and GLSL validation: **to confirm in CI**; on-device: **not run** — no device was available, so the discs, the fade and the star field are still unconfirmed on hardware. |
| Block light curve (`16cf74a`) | **The flat light floor replaced by a curve with an ambient minimum.** The fragment shader clamped the light with `max(max(vSky * uDayLight, vBlock), 0.05)`, so every combination below 5 percent produced exactly the same value: a cave, a shadowed face and the underside of an overhang were one grey and no amount of light level mattered under it. The light is now `mix(raw * raw, raw, 0.65)` mapped onto 0.06 to 1.0, which keeps full daylight at 1.0, steepens the dark end so levels below it stay distinguishable, and leaves the darkest block dim rather than black. `raw` is clamped to 0 to 1 so a light array read out of range cannot brighten a face. Build and GLSL validation: **to confirm in CI**; on-device: **not run**. |
| Chunk counters and water fog (`4252755`) | **Five chunk counts that mean one thing each, and a haze for water and lava.** The heartbeat file carried `chunks=` for the resident chunks and `meshes=` for the meshes, and `/stats` and the debug line reported meshes as `chunks=`, so one word was being read as four different figures. It now reports `requested` (the square of rings the render distance asks for), `generated` (`World.generatedChunks`, counted only when this level generates a chunk itself and not when one is read back from the store), `loaded` (resident), `meshed` (meshes that exist) and `drawn` (meshes submitted in this frame's opaque pass). Fog: the band under water and in the Nether was the terrain band and was switched off with the terrain toggle, so with the default `fog = false` there was no water or lava haze at all. The toggle now only turns off the distance fade, the water haze is 4 to 24 blocks, and the Nether haze 8 to 28; the terrain band starts at 80 percent of its end instead of a fixed 24 blocks behind it, which covered most of the view at a short render distance. Build and the JVM engine checks: **to confirm in CI**; on-device: **not run**. |
| Banners (`4d55534`) | **Added, with a defect found on the way.** All 16 `<colour>_banner` and 16 `<colour>_wall_banner` blocks: the measured recipe (six wool of the colour over a stick), a four value facing meta, the standing pole and cloth boxes and the wall cloth box, drawn only, and a broken wall banner drops the standing banner. **Found while adding them**: the mesher never drew a door, bed, button or plate — `BlockGeometry` had boxes for each and the engine checks asserted them, but `ChunkMeshBuilder.emitShape` had no case for those shapes, so the blocks were invisible while still colliding; and `World.raycast` stopped only in solid or plant blocks, so a button could never be pressed and a banner could never be hit. Every shape with measured boxes now draws from that table, a ray stops in anything drawn as a shape of its own, and the engine checks call the door geometry check (it was defined and never called) and assert that every measured shape has boxes for every meta. That door check then **failed and found a second defect**: `BlockGeometry.collisionBoxes` had no door case, so every door collided as a full cube and an open door still blocked its cell; a door now collides as its panel. Build: **to confirm in CI**; on-device: **not run**. Still missing: banner patterns, and torches, rails, levers, wires and lanterns, which have no shape of their own and are therefore neither drawn nor hit. |

## Definition of done for an inventory row

1. The behaviour exists in code and is reachable from normal play or a command.
2. Its entry in `docs/INVENTORY.md` states what is implemented and what is not.
3. At least one check above (automated or manual) covers it, and the check has been run.
4. Visual or content entries also have a screenshot or a described comparison saved with the
   change.

Rows that fail 1-4 stay `PARTIAL` or `PLANNED`. Marking a row `DONE` without the check is a
defect in this process, not a shortcut.
