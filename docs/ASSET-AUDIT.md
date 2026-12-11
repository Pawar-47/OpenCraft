# Asset and presentation audit against the reference client

Audit of `Client/` (Java Edition 26.4.1-rc-1, the signed Mojang build, ignored by git) against
this project, area by area, and the plan that closes each gap. **No file from the reference is copied
into this repository.** Its textures, models, sounds and GUI art are Mojang's; the project's asset
policy allows only original, generated or appropriately licensed art. What can be matched exactly is
**measurement and behaviour**: palette, contrast, tile structure, model geometry, GUI slot metrics,
font metrics, layout, and control mapping. That is what each row below commits to.

## What the reference contains, measured

| Area | Reference | Where |
| --- | --- | --- |
| Block textures | **1322 PNG** | `assets/minecraft/textures/block` |
| Block models | **2953 JSON** | `assets/minecraft/models/block` |
| Block states | **1288 JSON** | `assets/minecraft/blockstates` |
| Item models | **1658 JSON** | `assets/minecraft/items` |
| GUI sprites | **478 PNG** | `assets/minecraft/textures/gui/sprites` |
| Fonts | **3 providers**: `space`, bitmap `default`, `unifont` | `assets/minecraft/font` |
| Block atlas sources | `block/` directory plus conduit, bell body and enchanting book singles | `atlases/blocks.json` |
| GUI atlas sources | `gui/sprites` plus `mob_effect/` | `atlases/gui.json` |

## Our implementation against it

| Area | Ours today | State | Gap |
| --- | --- | --- | --- |
| Block textures | One 16×16 tile per block painted from base colour, style and a hash | `PARTIAL` | Per-block palettes, sub-tile detail, connected and directional textures, and every per-face variant (top/side/bottom) are missing, which is why surfaces still read as a wash compared with the reference |
| Block models | 12 shapes (cube, slab, stairs, fence, wall, pane, carpet, cross, gate, trapdoor, button, plate, door) | `PARTIAL` | 2953 model files against 12 shapes; every furniture, redstone and plant model is a shape approximation |
| Block states | 1 meta per cell, `Block.MAX_STATES = 16` | `PARTIAL` | Typed state schema: waterlogging, hinge, axis, distance, charges, age, power, connection sides |
| GUI art | Drawn from coloured rectangles and a 3×5 font, in the reference's own GUI pixel layout | `PARTIAL` | 478 reference GUI sprites; ours has none, so the container panel, slots, bevels and durability bar are drawn from rectangles at the reference's coordinates and colours (176×166 panel, 18×18 slots, 16×16 items) |
| Font | 3×5 bitmap, uppercase only | `PARTIAL` | Reference bitmap + unifont: 8 px line height, lowercase, per-glyph widths, accents |
| Sky | Procedural gradient, sun, moon, stars | `PARTIAL` | Horizon and ground meet at a hard line: fog was off after the grey report, so the terrain edge cuts against the sky |
| Water | 14/16 surface, translucent pass, underwater HUD tint | `PARTIAL` | Flowing heights per level, corner heights, fog under water matches the reference only approximately |
| Mob models | Oriented boxes with body, head, tail and fins | `PARTIAL` | Reference part hierarchies and animations |
| Controls | Left drag move, right drag look, tap break, hold or second finger place | `PARTIAL` | Reference mapping: tap attack/use, hold break, swipe and double-tap behaviours, controller and keyboard |
| Crafting menu | 3×3 grid, output, 36 slots, cursor click model, stack counts | `PARTIAL` | Reference layout and art: panel size, slot geometry, recipe book, shift-click, 2×2 inventory grid |

## Fix plan

Each phase is a file-by-file change with a check, in the order that removes the reported faults first.

### Phase A: the sky, horizon and ground seam (reported now, changed in this commit)

- `WorldRenderer`: fog is on by default again, but only as a band at the visible edge
  (`FOG_START = 44`, `FOG_END = 62` for a 48-block view), and its colour is the horizon colour
  the sky itself draws there. Terrain nearer than 44 blocks is untouched, and the edge dissolves
  into the sky instead of ending on a hard line, which is the "absurd meeting" reported.
- `SkyRenderer`: the below-horizon sky keeps the horizon colour (no darkening to a void), and the
  sun and moon only draw above the horizon with their angular distance divided only inside a
  hemisphere, which removed the stray discs seen when looking back down from the clouds.
- Check: `/fog` toggles, a screenshot at the horizon shows no hard line and no grey field.

### Phase B: textures at reference quality, block by block

- `TextureAtlas`: split the single 16×16 tile into per-face tiles (top, side, bottom) and add a palette
  table per block with the reference's measured average colours; add per-style structure at the scale the
  reference uses (1 px grain, 2 px mortar, 3 px bark grooves, 4 px plank seams).
- `Blocks`: declare the per-face tile set and the palette per block; the 1322 reference textures are
  grouped by family and each family is authored once (stone, dirt, wood, wool, metal, glass, plant) with
  the measured contrast range of the reference.
- Check: atlas audit that every block resolves all faces it draws, and a screenshot comparison per family.

### Phase C: GUI and font

- `HudRenderer`: replace rectangle panels with a generated GUI sprite set at reference metrics (18×18
  slots, 176×166 inventory, hotbar 182×22, hearts 9×9), drawn from original generated sprites.
- `crafting/CraftingScreen`: exact reference layout, shift-click, 2×2 inventory crafting, recipe book
  button.
- Font: adopt 8 px line height with per-glyph widths from `font/include/default.json`, lowercase and
  accents, and keep the 3×5 font only as a fallback.
- Check: a GUI layout test asserting every slot centre against the reference metrics, and a click test per
  action.

### Phase D: models and mobs

- `BlockShape`/`BlockGeometry`: add door hinge, bed, banner, candle, coral fan, bars, chain, grate and
  lantern shapes, each measured from the reference model JSON, family by family.
- `EntityRenderer`: part hierarchies and walk/swim animations for the 15 mob kinds.
- Check: geometry test per shape and an animation test per mob.

### Phase E: controls

- `GameActivity`: exact reference mapping — tap attacks or uses, holding breaks, dragging looks, second
  finger places, double-tap toggles flight in creative, and the on-screen buttons mirror the reference's
  touch layout.
- Check: a control test per input, and a device checklist.

## What this plan does not promise

Copying Mojang's textures, models, sounds or GUI images is not part of any phase. "At par" here means the
same palette, structure, metrics, layout and behaviour, drawn or generated originally, which is what the
asset policy in `docs/ARCHITECTURE.md` requires.
