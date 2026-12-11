# Architecture

## Language and platform policy

Java is the primary language for the application and for the game engine, as required. The only
platform-specific code is what Android cannot avoid:

- `android.app.Activity`, views and dialogs for the shell (`GameActivity`).
- `android.opengl.GLSurfaceView` / `GLES20` / `android.opengl.Matrix` for the surface and the
  matrix maths the platform provides.

Everything else — the registries, the generator, the simulation, the mesher, the command
dispatcher and the save format — is plain Java with no Android types, so it can be reused on
another platform or in a desktop harness without changes.

No third party library is used. The APK builds from the Android Gradle plugin and the platform
SDK alone, which keeps the dependency surface (and the licence surface) at zero.

## Packages

| Package | Responsibility |
| --- | --- |
| `dev.opencraft` | Activity, touch controls, HUD buttons, lifecycle, persistence trigger |
| `dev.opencraft.world` | Block prototypes, block registry, chunk storage, world access, ray casting, game rules and clock |
| `dev.opencraft.world.gen` | Noise, biome descriptors, biome table and climate selection, terrain and feature generation |
| `dev.opencraft.item` | Item prototypes, item registry, stacks, inventory |
| `dev.opencraft.crafting` | Recipe model (shaped/shapeless) and the recipe registry |
| `dev.opencraft.entity` | Player entity, movement, collision, AABB |
| `dev.opencraft.render` | Procedural atlas, shader program, chunk mesher, renderer |
| `dev.opencraft.command` | Command parsing and dispatch |
| `dev.opencraft.save` | Level header and chunk persistence |

## Data-first content

Content lives in data tables, not in branches of code:

- `Blocks` — one declarative row per block; registration order is the runtime id, so `air` is
  always 0. `BlockBuilder` is the only thing that knows the column set.
- `Items` — explicit entries for materials, food and utility items; tool and armour families are
  generated from six material rows so a family cannot ship incomplete; block items are generated
  from the block table.
- `Biomes` — one row per biome with climate, materials, vegetation identity and tints.
- `Recipes` — pattern + key pairs and shapeless ingredient lists.

Each registry exposes `count()`, `get(id)`, `byKey(key)` and `all()`. `Blocks.audit()` runs at
start up and fails loudly on duplicate keys, id mismatches, `air` not first or impossible state
counts. The registries are the single source of truth for `docs/INVENTORY.md`, and `/stats`
prints their live sizes so documentation never drifts from code silently.

## Simulation model

- The world advances in fixed 0.05 s ticks (20 per second), independent of frame rate.
- `WorldRenderer.onDrawFrame` accumulates real time and runs at most 4 ticks per frame, which
  keeps a stalled frame from producing a burst of catch-up ticks.
- `World.tick()` advances the clock and weather according to the game rules.
- `Player.tick()` reads the input fields written by the touch layer and performs movement with
  axis-separated AABB collision in steps of at most 0.2 blocks, so fast movement cannot tunnel
  through a wall.
- The render thread is the only writer of GL state and drives the simulation. The activity writes
  player input fields and also issues discrete actions (block edits, commands, portal travel,
  respawn) directly on the UI thread. That direct mutation is a known defect, recorded in
  `docs/INVENTORY.md`, and Stage 1 of the performance plan moves it to a game-thread command
  queue. Until then, treat UI-thread world mutation as unsafe rather than as an invariant.
- The camera is rendered by interpolating between the previous and the current tick state with the
  tick accumulator. Physics never reads the interpolated values, and a teleport or respawn syncs
  the previous state so the camera does not sweep across the distance.

## Chunk streaming

Per frame:

1. Generate at most 3 missing chunks inside the view radius plus one ring (the ring exists so
   border faces are culled correctly).
2. Build at most 2 chunk meshes for chunks that have no mesh or are flagged dirty.
3. Drop meshes farther than the view radius plus one.
4. Evict at most 2 chunks farther than the view radius plus two, writing the ones the player
   changed first.

Eviction is what keeps memory flat. A chunk holds about half a megabyte, so without it the map
grows for as long as the player walks — a few hundred metres is enough to exhaust the heap. The
level file lists every chunk the world has produced, resident or not (`World.knownChunks`), so an
evicted chunk is found again: `World.chunk` asks the `LevelStorage` source for it before it asks
the generator. A generated chunk the player never changed is not written at all; the generator
reproduces it exactly, which `/selftest` asserts.

Chunk writes on eviction happen on the render thread, at most two per frame. That is a hitch at
the moment a chunk leaves the radius, and moving the write to the save thread is part of Stage 4.

Generation runs synchronously in `onDrawFrame`. That is the main source of frame hitching while
moving and is Stage 3 of the performance plan: generate, light and mesh on a bounded worker, and
drain completed work on the GL thread.

A chunk mesh only contains exposed faces: a face is skipped when the neighbour occludes it. That
is what makes a 16x384x16 column drawable; section-level empty checks (`Chunk.isSectionEmpty`)
are already in place for the next optimisation pass.

## Rendering pipeline

- GLES2, one texture: an atlas of 16x16 pixel tiles, one per block plus a neutral tile for
  entity boxes. Its grid is the smallest power of two that holds the whole registry, starting at
  32 by 32 tiles, and the atlas refuses to start rather than wrap a tile index if the registry
  would need more than 128 tiles a side.
- `TextureAtlas` paints each tile at run time from the block's base colour and a texture style
  (grains, planks, bark, rings, leaves, ore speckles, mortar, glass edges, wool weave, metal
  streaks, plant silhouettes, crop rows) with a deterministic per-pixel hash.
- Vertex format: position (3), atlas UV (2), sky light (1), block light (1), tint (3), 40 bytes
  per vertex, uploaded into a vertex buffer object per mesh through one shared staging buffer.
  A mesh used to be a client-side direct float buffer, which kept every mesh twice — once in
  native memory and again in the driver — and that duplication, not the chunk data, was the
  largest allocation in the process.
- The shader discards below an alpha test, multiplies the texel by the vertex tint and by a light
  curve over `max(skyLight * daylight, blockLight)`, and mixes toward the fog colour with
  distance. The light curve is `mix(raw * raw, raw, 0.65)` mapped onto 0.06 to 1.0, so the dark
  end is steep and the darkest block is dim rather than black; it used to be a flat
  `max(light, 0.05)`, which made every level below 5 percent the same grey.
- The fog is per pass and off in every one of them while `World.fog` is false, which is the
  default after the report that only two or three chunks were visible and the rest was fog: the
  distance fade (off unless `/fog`, and then from 80 percent of its end to four blocks inside the
  render distance), the water haze (4 to 24 blocks), the Nether haze (8 to 28) and the sky's
  horizon colour that the terrain fog uses all follow that one switch. Past the terrain edge the sky
  shows, because no chunk is generated beyond the render distance.
- `LightEngine` fills sky light per column (15 down to the first opaque block) and flood fills
  block light from emitters. Known gaps: sky light does not bleed sideways into cave mouths, and
  there is no ambient occlusion.
- There is a liquid pass with blending and an underwater tint, and a HUD pass. There is no sorted
  transparent pass, so glass is drawn in the opaque pass with an alpha test.

## Persistence format

`<filesDir>/world/level.dat` — gzip `DataOutputStream`:

```
int    format (2)
long   seed
long   gameTime
double playerX, playerY, playerZ
float  yaw, pitch
int    chunkCount
UTF    chunk file names (chunkCount of them)
bool   flying
float  health
float  food
int    selectedSlot
int    itemId/count/damage per main slot (-1 itemId for empty)
```

`<filesDir>/world/chunks/<cx>_<cz>.chunk` — gzip:

```
int    format (2)
int    chunkX, chunkZ
short  block ids, 16 * 16 * 384 entries
byte   meta, 16 * 16 * 384 entries
```

Format 2 rejects a level or chunk written against the older block ids, which no longer mean
the same blocks. Light is recomputed on load rather than stored.

The inventory section stores each slot's item key, not its registration index, because ids are
positional: adding an item anywhere but the end of the table would otherwise renumber every item
after it and a saved sword would load as something else. Levels written with the earlier id-based
section are still read, using the marker that opens the new one to tell them apart.

Chunk files carry their own coordinates and format id, so loading tolerates a partially written
directory: an unreadable chunk is skipped instead of failing the whole level. Saving runs on a
daemon thread after the surface pauses, so it cannot block the frame loop.

The level file lists every chunk the world has produced and every resident chunk is written when
the surface pauses. A chunk the player changed is written when it is evicted, so an edit survives
leaving the area even before the next save. Both the level file and a chunk file are written to a
temporary file and renamed into place, so a save that is interrupted or fails halfway leaves the
previous readable copy instead of a truncated one.

## Asset policy

Every visual and audio asset must be original work, generated by code, or appropriately
licensed with the licence recorded. Today that means:

- Textures: painted procedurally by `TextureAtlas`. No image file ships in the APK.
- Models: derived from block definitions by `ChunkMeshBuilder`.
- Audio: none yet. Phase 10 must add original or licensed audio and record its provenance.

Copying assets or source code from another implementation is not acceptable under any phase.

## Known architectural debt

| Item | Consequence | Stage |
| --- | --- | --- |
| 4-bit meta instead of typed block states | Cannot express waterlogged/facing/half combinations fully | 2 |
| Registries are static Java tables | No pack loading, no per-world content | 2 and 11 |
| Generation, lighting and CPU meshing on the render thread | Frame hitching when moving fast | 3 |
| World, chunks and player are mutated from the UI thread | Data races, stale reads, iteration hazards | 1 |
| Out-of-range chunk writes happen on the render thread | A hitch when a chunk with edits leaves the radius | 4 |
| The known-chunk list is a set of `Long` objects held in memory forever | A few hundred kilobytes per long exploration | 4 |
| No camera frustum culling | Chunks behind the camera are still submitted | 5 |
| Vertex and light arrays are two full-volume `byte[]` per chunk with no section counts | ~480 KiB per chunk and a scanning mesher | 5 |
| Sky light does not cross chunk borders | Lighting seams at borders | 5 |
| Entity boxes are rebuilt every frame | Mob and item cost grows with counts | 6 |
| No render interpolation | 20 Hz stepping at 60 FPS (fixed in this change) | 6 |
| Meshing walks the full column | Wasted work on empty sky sections | 5 |
