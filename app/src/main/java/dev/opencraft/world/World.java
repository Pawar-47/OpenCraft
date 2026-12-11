package dev.opencraft.world;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.opencraft.entity.Mob;
import dev.opencraft.entity.Player;
import dev.opencraft.world.gen.ChunkGenerator;
import dev.opencraft.world.gen.NetherGenerator;
import dev.opencraft.world.gen.TerrainGenerator;

/**
 * The world: the chunk map, the generator, the clock and the block access layer every other
 * system goes through (renderer, player physics, commands, redstone).
 */
public final class World {

    /** Ticks in one full day/night cycle of the reference version. */
    public static final int DAY_LENGTH = 24000;
    /** Fixed simulation rate of the reference version. */
    public static final int TICKS_PER_SECOND = 20;

    /** The dimensions this game can visit. */
    public enum Dimension {
        OVERWORLD,
        NETHER
    }

    public final Dimension dimension;

    public long seed;
    public long gameTime;

    /** 0 clear, 1 rain, 2 thunder, matching the reference version's weather states. */
    public int weather;
    public int weatherTicks;

    /**
     * Fog. Off, for every pass: the report was that only two or three chunks were visible and
     * everything beyond them was fog, so the renderer mixes nothing toward the fog colour — not
     * the distance fade, not the water haze and not the Nether haze — while this is false.
     * {@code /fog} turns it on for comparison. What the report sees past the terrain edge is the
     * sky, because the terrain ends at the render distance in {@link #viewChunks}.
     */
    public boolean fog = false;

    /** Draws a magenta probe cube in front of the camera; {@code /probe} toggles it. */
    public boolean probe;

    /** Game rule table. Values are stored as strings like the reference version's commands. */
    public final Map<String, String> gamerules = new HashMap<>();

    /** Living mobs of this world. */
    public final dev.opencraft.entity.MobManager mobs = new dev.opencraft.entity.MobManager();

    /** The crafting screen state: its grid and whether it is open. */
    public final dev.opencraft.crafting.CraftingScreen crafting = new dev.opencraft.crafting.CraftingScreen();

    /**
     * Render distance in chunks, 1 to 32. The cap is a memory budget, not a rendering limit: one
     * chunk holds 16x384x16 block ids, meta and two light arrays, about 1 MB of Java heap, so 12
     * chunks of radius (625 chunks, about 620 MB) ran the 512 MB heap out after 1,466 frames. The
     * default of 6 chunks is 169 chunks, about 170 MB, which leaves room for the meshes.
     */
    public static final int MIN_VIEW_CHUNKS = 1;
    public static final int MAX_VIEW_CHUNKS = 32;
    public int viewChunks = 6;

    /** Sets the render distance, clamped to the range the setting offers. */
    public void setViewChunks(int chunks) {
        viewChunks = chunks < MIN_VIEW_CHUNKS ? MIN_VIEW_CHUNKS
                : chunks > MAX_VIEW_CHUNKS ? MAX_VIEW_CHUNKS : chunks;
    }

    private final Map<Long, Chunk> chunks = new java.util.concurrent.ConcurrentHashMap<>();
    /** Every chunk this level has ever produced, resident or not, so eviction loses nothing. */
    private final Set<Long> knownChunks = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /**
     * Chunks this level generated itself, counted since the level started. A chunk read back from
     * the store is not counted again, so the figure says how much terrain work was done rather
     * than how many chunks happen to be resident.
     */
    public int generatedChunks;
    private final List<int[]> pendingButtons = new ArrayList<>();
    private ChunkSource chunkSource;
    private ChunkGenerator generator;

    /**
     * Loads and stores chunks that are not resident. Without one, an evicted chunk is generated
     * again and its edits are lost, so the world must be given a source before it evicts.
     */
    public interface ChunkSource {
        /** @return the stored chunk, or {@code null} when it was never written */
        Chunk readChunk(int cx, int cz);

        void writeChunk(Chunk chunk);
    }

    public World(long seed) {
        this(Dimension.OVERWORLD, seed);
    }

    public World(Dimension dimension, long seed) {
        this.dimension = dimension;
        this.seed = seed;
        this.generator = createGenerator(dimension, seed);
        gamerules.put("doDaylightCycle", "true");
        gamerules.put("doWeatherCycle", "true");
        gamerules.put("doMobSpawning", "true");
        gamerules.put("doFireTick", "true");
        gamerules.put("keepInventory", "false");
        gamerules.put("mobGriefing", "true");
        gamerules.put("naturalRegeneration", "true");
        gamerules.put("randomTickSpeed", "3");
        gamerules.put("commandBlockOutput", "true");
        gamerules.put("doImmediateRespawn", "false");
        gamerules.put("showCoordinates", "true");
        gamerules.put("spawnRadius", "10");
        gamerules.put("difficulty", "normal");
    }

    public void reseed(long seed) {
        this.seed = seed;
        this.generator = createGenerator(dimension, seed);
    }

    private static ChunkGenerator createGenerator(Dimension dimension, long seed) {
        return dimension == Dimension.NETHER ? new NetherGenerator(seed) : new TerrainGenerator(seed);
    }

    public ChunkGenerator generator() {
        return generator;
    }

    // ------------------------------------------------------------------ chunk access

    public Chunk getChunk(int cx, int cz) {
        return chunks.get(Chunk.key(cx, cz));
    }

    /** True when the chunk covering this column is already generated or loaded. */
    public boolean isLoaded(int x, int z) {
        return chunks.containsKey(Chunk.key(x >> 4, z >> 4));
    }

    /**
     * Returns the chunk at this position, generating terrain and features on first use.
     *
     * <p>The generated chunk is published only after generation succeeded, so an exception cannot
     * leave a half-built chunk in the map that blocks every later retry.</p>
     */
    public Chunk chunk(int cx, int cz) {
        long key = Chunk.key(cx, cz);
        Chunk existing = chunks.get(key);
        if (existing != null) return existing;

        // A chunk that was evicted is read back before the generator is asked for it.
        if (knownChunks.contains(key) && chunkSource != null) {
            Chunk stored = chunkSource.readChunk(cx, cz);
            if (stored != null) {
                chunks.put(key, stored);
                return stored;
            }
        }

        Chunk generated = new Chunk(cx, cz);
        generator.generate(generated);
        generated.populated = true;
        generated.dirty = true;
        chunks.put(key, generated);
        knownChunks.add(key);
        generatedChunks++;
        return generated;
    }

    public void putChunk(Chunk chunk) {
        chunks.put(Chunk.key(chunk.x, chunk.z), chunk);
        knownChunks.add(Chunk.key(chunk.x, chunk.z));
    }

    public void setChunkSource(ChunkSource source) {
        this.chunkSource = source;
    }

    /** Chunks this level has produced, resident or evicted. Chunk stores persist this set. */
    public Set<Long> knownChunks() {
        return knownChunks;
    }

    /**
     * Evicts the chunks that lie farther than {@code radius} chunks from the given centre,
     * writing the ones with unsaved edits first.
     *
     * <p>Without this the chunk map grows for as long as the player walks: each chunk holds about
     * half a megabyte, so a few hundred metres of exploration is enough to exhaust the heap.</p>
     *
     * @return how many chunks were evicted, at most {@code budget}
     */
    public int trimChunks(int centerX, int centerZ, int radius, int budget) {
        int evicted = 0;
        for (Chunk chunk : chunks.values()) {
            if (evicted >= budget) break;
            int dx = chunk.x - centerX;
            int dz = chunk.z - centerZ;
            if (Math.abs(dx) <= radius && Math.abs(dz) <= radius) continue;
            if (chunk.modified && chunkSource != null) {
                try {
                    chunkSource.writeChunk(chunk);
                    chunk.modified = false;
                } catch (RuntimeException problem) {
                    // Keep it resident rather than dropping the edits; it is retried next frame.
                    continue;
                }
            }
            chunks.remove(Chunk.key(chunk.x, chunk.z), chunk);
            evicted++;
        }
        return evicted;
    }

    public Collection<Chunk> loadedChunks() {
        return Collections.unmodifiableCollection(chunks.values());
    }

    public List<Chunk> chunksWithin(int cx, int cz, int radius) {
        List<Chunk> list = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                Chunk c = getChunk(cx + dx, cz + dz);
                if (c != null) list.add(c);
            }
        }
        return list;
    }

    /** Drops a chunk from memory. Use {@link #trimChunks} instead unless it was just stored. */
    public void unloadChunk(int cx, int cz) {
        chunks.remove(Chunk.key(cx, cz));
    }

    // ------------------------------------------------------------------ block access

    public int getBlockId(int x, int y, int z) {
        if (!Chunk.contains(y)) return 0;
        Chunk chunk = getChunk(x >> 4, z >> 4);
        if (chunk == null) return 0;
        return chunk.getBlockId(x & 15, y, z & 15);
    }

    /** Like {@link #getBlockId(int, int, int)} but generates the chunk if needed. */
    public int blockIdAt(int x, int y, int z) {
        if (!Chunk.contains(y)) return 0;
        return chunk(x >> 4, z >> 4).getBlockId(x & 15, y, z & 15);
    }

    public void setBlockId(int x, int y, int z, int id) {
        if (!Chunk.contains(y)) return;
        int lx = x & 15;
        int lz = z & 15;
        Chunk chunk = chunk(x >> 4, z >> 4);
        // Read the old block before it is replaced: a door owns the cell above or below it,
        // and breaking one half has to take the other half with it.
        Block previous = Blocks.get(chunk.getBlockId(lx, y, lz));
        int previousMeta = chunk.getMeta(lx, y, lz);
        chunk.setBlockId(lx, y, lz, id);
        chunk.dirty = true;
        chunk.lightDirty = true;
        chunk.modified = true;

        // A block on a chunk border also owns a face in the neighbouring chunk's mesh, so that
        // mesh has to be rebuilt too. Interior edits leave the neighbours alone.
        if (lx == 0) markNeighbourDirty(chunk.x - 1, chunk.z);
        if (lx == 15) markNeighbourDirty(chunk.x + 1, chunk.z);
        if (lz == 0) markNeighbourDirty(chunk.x, chunk.z - 1);
        if (lz == 15) markNeighbourDirty(chunk.x, chunk.z + 1);

        if (id == Blocks.AIR.id
                && (previous.shape == BlockShape.DOOR || previous.shape == BlockShape.BED)) {
            int otherY = (previousMeta & 2) == 2 ? y - 1 : y + 1;
            setBlockId(x, otherY, z, id);
        }
    }

    private void markNeighbourDirty(int cx, int cz) {
        Chunk neighbour = getChunk(cx, cz);
        if (neighbour != null) neighbour.dirty = true;
    }

    public void setBlockMeta(int x, int y, int z, int meta) {
        if (!Chunk.contains(y)) return;
        Chunk chunk = chunk(x >> 4, z >> 4);
        chunk.setMeta(x & 15, y, z & 15, meta);
        chunk.dirty = true;
        chunk.lightDirty = true;
        chunk.modified = true;
    }

    // ------------------------------------------------------------------ redstone

    /** Recompute the redstone network touching this cell. */
    public void updateRedstone(int x, int y, int z) {
        RedstoneEngine.update(this, x, y, z);
    }

    /** A button stays pressed for the given number of ticks, then releases. */
    public void pressButton(int x, int y, int z, int ticks) {
        setBlockMeta(x, y, z, 1);
        updateRedstone(x, y, z);
        pendingButtons.add(new int[]{x, y, z, ticks});
    }

    private void tickButtons() {
        for (int i = pendingButtons.size() - 1; i >= 0; i--) {
            int[] pending = pendingButtons.get(i);
            pending[3]--;
            if (pending[3] > 0) continue;
            setBlockMeta(pending[0], pending[1], pending[2], 0);
            updateRedstone(pending[0], pending[1], pending[2]);
            pendingButtons.remove(i);
        }
    }

    // ------------------------------------------------------------------ pressure plates

    /** Plate cells pressed on the previous tick, so a released plate is switched off again. */
    private final List<int[]> pressedPlates = new ArrayList<>();
    private final List<int[]> wantedPlates = new ArrayList<>();

    /**
     * Presses every pressure plate an entity stands on and releases the rest, then updates the
     * redstone around each change. Entities decide a plate, so this runs with the player.
     */
    public void tickPressurePlates(Player player) {
        wantedPlates.clear();
        collectPlateUnder(player.x, player.y, player.z);
        for (Mob mob : mobs.mobs()) collectPlateUnder(mob.x, mob.y, mob.z);

        for (int i = pressedPlates.size() - 1; i >= 0; i--) {
            int[] cell = pressedPlates.get(i);
            if (containsCell(wantedPlates, cell[0], cell[1], cell[2])) continue;
            setBlockMeta(cell[0], cell[1], cell[2], 0);
            updateRedstone(cell[0], cell[1], cell[2]);
            pressedPlates.remove(i);
        }
        for (int[] cell : wantedPlates) {
            if (containsCell(pressedPlates, cell[0], cell[1], cell[2])) continue;
            setBlockMeta(cell[0], cell[1], cell[2], 1);
            updateRedstone(cell[0], cell[1], cell[2]);
            pressedPlates.add(cell);
        }
    }

    /** Records the plate cell a body at these coordinates stands on, when there is one. */
    private void collectPlateUnder(double x, double y, double z) {
        int bx = (int) Math.floor(x);
        int by = (int) Math.floor(y - 0.02);
        int bz = (int) Math.floor(z);
        if (!Chunk.contains(by)) return;
        if (getBlock(bx, by, bz).shape != BlockShape.PLATE) return;
        if (containsCell(wantedPlates, bx, by, bz)) return;
        wantedPlates.add(new int[]{bx, by, bz});
    }

    private static boolean containsCell(List<int[]> cells, int x, int y, int z) {
        for (int[] cell : cells) {
            if (cell[0] == x && cell[1] == y && cell[2] == z) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ doors

    /** Opens or closes both halves of the door whose cell this is. */
    public void toggleDoor(int x, int y, int z) {
        if (getBlock(x, y, z).shape != BlockShape.DOOR) return;
        int lowerY = (getBlockMeta(x, y, z) & 2) == 2 ? y - 1 : y;
        int upperY = lowerY + 1;
        if (!Chunk.contains(upperY)) return;
        int lower = getBlockMeta(x, lowerY, z);
        int open = (lower & 1) == 1 ? 0 : 1;
        setBlockMeta(x, lowerY, z, (lower & ~1) | open);
        setBlockMeta(x, upperY, z, (getBlockMeta(x, upperY, z) & ~1) | open);
        updateRedstone(x, y, z);
    }

    public int getBlockMeta(int x, int y, int z) {        if (!Chunk.contains(y)) return 0;
        Chunk chunk = getChunk(x >> 4, z >> 4);
        return chunk == null ? 0 : chunk.getMeta(x & 15, y, z & 15);
    }

    public Block getBlock(int x, int y, int z) {
        return Blocks.get(getBlockId(x, y, z));
    }

    public boolean isSolid(int x, int y, int z) {
        return getBlock(x, y, z).solid;
    }

    public boolean isOpaque(int x, int y, int z) {
        return getBlock(x, y, z).opaque;
    }

    public boolean isLiquid(int x, int y, int z) {
        return getBlock(x, y, z).liquid;
    }

    // ------------------------------------------------------------------ light

    public int skyLightAt(int x, int y, int z) {
        if (!Chunk.contains(y)) return y >= Chunk.MAX_Y ? 15 : 0;
        Chunk chunk = getChunk(x >> 4, z >> 4);
        return chunk == null ? 15 : chunk.getSkyLight(x & 15, y, z & 15);
    }

    public int blockLightAt(int x, int y, int z) {
        if (!Chunk.contains(y)) return 0;
        Chunk chunk = getChunk(x >> 4, z >> 4);
        return chunk == null ? 0 : chunk.getBlockLight(x & 15, y, z & 15);
    }

    /** Recompute the light of the chunk covering this position and flag it for a new mesh. */
    public void relight(int x, int z) {
        Chunk chunk = getChunk(x >> 4, z >> 4);
        if (chunk == null) return;
        chunk.lightDirty = true;
        chunk.dirty = true;
        Chunk west = getChunk(chunk.x - 1, chunk.z);
        Chunk east = getChunk(chunk.x + 1, chunk.z);
        Chunk north = getChunk(chunk.x, chunk.z - 1);
        Chunk south = getChunk(chunk.x, chunk.z + 1);
        if (west != null) {
            west.lightDirty = true;
            west.dirty = true;
        }
        if (east != null) {
            east.lightDirty = true;
            east.dirty = true;
        }
        if (north != null) {
            north.lightDirty = true;
            north.dirty = true;
        }
        if (south != null) {
            south.lightDirty = true;
            south.dirty = true;
        }
    }

    /** True when nothing opaque stands between this position and the sky. */
    public boolean isSkyExposed(int x, int y, int z) {
        Chunk chunk = getChunk(x >> 4, z >> 4);
        if (chunk == null) return true;
        int lx = x & 15;
        int lz = z & 15;
        for (int yy = y + 1; yy < Chunk.MAX_Y; yy++) {
            if (Blocks.get(chunk.getBlockId(lx, yy, lz)).opaque) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ time

    public void tick() {
        if (Boolean.parseBoolean(gamerules.get("doDaylightCycle"))) {
            gameTime++;
        }
        tickButtons();
        if (Boolean.parseBoolean(gamerules.get("doWeatherCycle"))) {
            if (weatherTicks > 0) {
                weatherTicks--;
                if (weatherTicks == 0) weather = 0;
            } else {
                // deterministic weather cycle: rain for a while, then clear for longer
                long phase = gameTime % 24000L;
                if (phase == 0L) weather = (gameTime / 24000L) % 8 == 0 ? 1 : 0;
            }
        }
    }

    public String gamerule(String name) {
        return gamerules.get(name);
    }

    public boolean setGamerule(String name, String value) {
        if (!gamerules.containsKey(name)) return false;
        gamerules.put(name, value);
        return true;
    }

    /** Day progress in [0,1), 0 at sunrise like the reference version's day time. */
    public double timeOfDay() {
        return (gameTime % DAY_LENGTH) / (double) DAY_LENGTH;
    }

    public boolean isDay() {
        double t = timeOfDay();
        return t < 0.5;
    }

    // ------------------------------------------------------------------ ray casting

    /** A block hit from {@link #raycast(double, double, double, double, double, double, double)}. */
    public static final class Hit {
        public final int x;
        public final int y;
        public final int z;
        /** The empty cell in front of the hit face, used for placement. */
        public final int placeX;
        public final int placeY;
        public final int placeZ;

        Hit(int x, int y, int z, int placeX, int placeY, int placeZ) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.placeX = placeX;
            this.placeY = placeY;
            this.placeZ = placeZ;
        }
    }

    /**
     * Walks the ray cell by cell (the Amanatides and Woo traversal) and returns the first block
     * the ray stops in, together with the previous cell for block placement.
     *
     * <p>A ray is a read: it never generates a chunk. If it reaches a column that is not loaded
     * it reports no hit and leaves that chunk to the streaming queue, so a tap cannot run terrain
     * generation.</p>
     */
    public Hit raycast(double ox, double oy, double oz, double dx, double dy, double dz, double maxDistance) {
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1e-6) return null;
        dx /= length;
        dy /= length;
        dz /= length;

        int x = (int) Math.floor(ox);
        int y = (int) Math.floor(oy);
        int z = (int) Math.floor(oz);

        int stepX = dx > 0 ? 1 : -1;
        int stepY = dy > 0 ? 1 : -1;
        int stepZ = dz > 0 ? 1 : -1;

        double tDeltaX = dx == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dx);
        double tDeltaY = dy == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dy);
        double tDeltaZ = dz == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dz);

        double tMaxX = dx == 0 ? Double.POSITIVE_INFINITY
                : (dx > 0 ? (x + 1 - ox) : (ox - x)) / Math.abs(dx);
        double tMaxY = dy == 0 ? Double.POSITIVE_INFINITY
                : (dy > 0 ? (y + 1 - oy) : (oy - y)) / Math.abs(dy);
        double tMaxZ = dz == 0 ? Double.POSITIVE_INFINITY
                : (dz > 0 ? (z + 1 - oz) : (oz - z)) / Math.abs(dz);

        int previousX = x;
        int previousY = y;
        int previousZ = z;
        double travelled = 0;

        while (travelled <= maxDistance) {
            if (!isLoaded(x, z)) return null;
            Block block = Blocks.get(getBlockId(x, y, z));
            if (targetable(block)) {
                return new Hit(x, y, z, previousX, previousY, previousZ);
            }
            previousX = x;
            previousY = y;
            previousZ = z;

            if (tMaxX < tMaxY && tMaxX < tMaxZ) {
                x += stepX;
                travelled = tMaxX;
                tMaxX += tDeltaX;
            } else if (tMaxY < tMaxZ) {
                y += stepY;
                travelled = tMaxY;
                tMaxY += tDeltaY;
            } else {
                z += stepZ;
                travelled = tMaxZ;
                tMaxZ += tDeltaZ;
            }
        }
        return null;
    }

    /**
     * Whether a ray stops in this block. It stops in anything solid and in anything drawn as a
     * shape of its own, which is how a button, a plate, a door or a banner can be hit although
     * it has no collision. Air and liquids are passed through.
     */
    private static boolean targetable(Block block) {
        if (block.isAir() || block.liquid) return false;
        return block.solid || block.plant || block.shape != BlockShape.CUBE;
    }
}
