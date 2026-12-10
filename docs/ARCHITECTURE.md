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
- `WorldRenderer.onDrawFrame` accumulates real time and runs at most 8 ticks per frame, which
  keeps a stalled frame from producing a burst of catch-up ticks.
- `World.tick()` advances the clock and weather according to the game rules.
- `Player.tick()` reads the input fields written by the touch layer and performs movement with
  axis-separated AABB collision in steps of at most 0.2 blocks, so fast movement cannot tunnel
  through a wall.
- The render thread is the only writer of GL state and drives the simulation; the activity only
  writes player input fields, which keeps the UI thread out of the world entirely.

## Chunk streaming

Per frame:

1. Generate at most 4 missing chunks inside the view radius plus one ring (the ring exists so
   border faces are culled correctly).
2. Build at most 2 chunk meshes for chunks that have no mesh or are flagged dirty.
3. Drop meshes farther than the view radius plus one.

A chunk mesh only contains exposed faces: a face is skipped when the neighbour occludes it. That
is what makes a 16x384x16 column drawable; section-level empty checks (`Chunk.isSectionEmpty`)
are already in place for the next optimisation pass.

## Rendering pipeline

- GLES2, one texture: a 512x512 atlas holding 32x32 tiles of 16x16 pixels.
- `TextureAtlas` paints each tile at run time from the block's base colour and a texture style
  (grains, planks, bark, rings, leaves, ore speckles, mortar, glass edges, wool weave, metal
  streaks, plant silhouettes, crop rows) with a deterministic per-pixel hash.
- Vertex format: position (3), atlas UV (2), face light (1), 24 bytes per vertex, drawn with
  client-side direct float buffers.
- The shader discards alpha under 0.5 and multiplies the texel by the face light factor.
- Face light today is a fixed per-direction shade. The light engine and ambient occlusion are
  phase 3; this is recorded in the inventory as a placeholder, not as parity.

## Persistence format

`<filesDir>/world/level.dat` — gzip `DataOutputStream`:

```
int    format (1)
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
int    format (1)
int    chunkX, chunkZ
short  block ids, 16 * 16 * 384 entries
byte   meta, 16 * 16 * 384 entries
```

Chunk files carry their own coordinates and format id, so loading tolerates a partially written
directory: an unreadable chunk is skipped instead of failing the whole level. Saving runs on a
daemon thread after the surface pauses, so it cannot block the frame loop.

## Asset policy

Every visual and audio asset must be original work, generated by code, or appropriately
licensed with the licence recorded. Today that means:

- Textures: painted procedurally by `TextureAtlas`. No image file ships in the APK.
- Models: derived from block definitions by `ChunkMeshBuilder`.
- Audio: none yet. Phase 10 must add original or licensed audio and record its provenance.

Copying assets or source code from another implementation is not acceptable under any phase.

## Known architectural debt

| Item | Consequence | Phase |
| --- | --- | --- |
| 4-bit meta instead of typed block states | Cannot express waterlogged/facing/half combinations fully | 2 |
| Registries are static Java tables | No pack loading, no per-world content | 2 and 11 |
| Chunk generation on the render thread | Frame hitching when moving fast | 14 |
| Fixed face shading instead of a light engine | Lighting is not parity | 3 |
| No transparent pass | Water and glass are not sorted | 3 |
| Meshing walks the full column | Wasted work on empty sky sections | 14 |
