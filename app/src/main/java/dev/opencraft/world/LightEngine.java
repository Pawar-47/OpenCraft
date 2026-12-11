package dev.opencraft.world;

/**
 * The light engine: sky light and block light, each a 0..15 value per cell.
 *
 * <p>Sky light is filled per column: 15 from the build limit down to the first opaque block,
 * 0 below it. That is the cheap, exact part of the model. Block light is seeded by every
 * emitting block and flood filled with one level lost per step, so torches, glowstone and lava
 * light the cells around them and stop at opaque blocks.</p>
 *
 * <p>Known simplification, recorded in the inventory: sky light does not bleed sideways into
 * cave mouths. Underground is therefore dark, which the reference also is away from an opening,
 * but the gradient at an entrance is missing until the full flood is added.</p>
 */
public final class LightEngine {

    public static final int MAX_LEVEL = 15;

    /**
     * Scratch flood-fill queue, shared because the light pass runs on one thread (the render
     * thread). Allocating one per chunk cost nearly 400 KiB of garbage per lit chunk, which at two
     * chunks a frame kept the collector running continuously.
     */
    private static final int[] QUEUE = new int[Chunk.VOLUME];

    private LightEngine() {
    }

    /** Fills the sky light and block light arrays of one chunk. */
    public static void lightChunk(Chunk chunk) {
        chunk.clearLight();
        fillSkyLight(chunk);
        floodBlockLight(chunk);
        chunk.lit = true;
        chunk.lightDirty = false;
        chunk.dirty = true;
    }

    private static void fillSkyLight(Chunk chunk) {
        for (int lx = 0; lx < Chunk.SIZE; lx++) {
            for (int lz = 0; lz < Chunk.SIZE; lz++) {
                for (int y = Chunk.MAX_Y - 1; y >= Chunk.MIN_Y; y--) {
                    if (Blocks.get(chunk.getBlockId(lx, y, lz)).opaque) break;
                    chunk.setSkyLight(lx, y, lz, MAX_LEVEL);
                }
            }
        }
    }

    private static void floodBlockLight(Chunk chunk) {
        int[] queue = QUEUE;
        int tail = 0;

        for (int lx = 0; lx < Chunk.SIZE; lx++) {
            for (int lz = 0; lz < Chunk.SIZE; lz++) {
                for (int y = Chunk.MIN_Y; y < Chunk.MAX_Y; y++) {
                    Block block = Blocks.get(chunk.getBlockId(lx, y, lz));
                    int emission = block.light;
                    int meta = chunk.getMeta(lx, y, lz);
                    // A lamp only emits while it is powered; its meta carries that state.
                    if (block == Blocks.REDSTONE_LAMP) {
                        emission = (meta & 1) == 1 ? MAX_LEVEL : 0;
                    } else if (block.shape == BlockShape.CANDLE) {
                        // A candle emits three levels while it is lit and nothing while it is not.
                        emission = (meta & 4) == 4 ? 3 : 0;
                    } else if (block.shape == BlockShape.CANDLE_CAKE) {
                        emission = (meta & 1) == 1 ? 3 : 0;
                    }
                    if (emission <= 0) continue;
                    chunk.setBlockLight(lx, y, lz, emission);
                    if (tail < queue.length) queue[tail++] = index(lx, y, lz);
                }
            }
        }

        int head = 0;
        while (head < tail) {
            int index = queue[head++];
            int lx = index / (Chunk.SIZE * Chunk.HEIGHT);
            int remainder = index % (Chunk.SIZE * Chunk.HEIGHT);
            int lz = remainder / Chunk.HEIGHT;
            int y = remainder % Chunk.HEIGHT + Chunk.MIN_Y;

            int level = chunk.getBlockLight(lx, y, lz);
            if (level <= 0) continue;
            int next = level - 1;
            if (next <= 0) continue;

            for (int direction = 0; direction < 6; direction++) {
                int nx = lx + (direction == 0 ? 1 : direction == 1 ? -1 : 0);
                int ny = y + (direction == 2 ? 1 : direction == 3 ? -1 : 0);
                int nz = lz + (direction == 4 ? 1 : direction == 5 ? -1 : 0);
                if (nx < 0 || nx >= Chunk.SIZE || nz < 0 || nz >= Chunk.SIZE) continue;
                if (!Chunk.contains(ny)) continue;
                if (Blocks.get(chunk.getBlockId(nx, ny, nz)).opaque) continue;
                if (chunk.getBlockLight(nx, ny, nz) >= next) continue;
                chunk.setBlockLight(nx, ny, nz, next);
                if (tail < queue.length) queue[tail++] = index(nx, ny, nz);
            }
        }
    }

    private static int index(int lx, int y, int lz) {
        return ((lx * Chunk.SIZE) + lz) * Chunk.HEIGHT + (y - Chunk.MIN_Y);
    }
}
