package dev.opencraft.world;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * A 16 x 384 x 16 column of the world, matching the reference version's overworld build
 * limits (-64 .. 319) split into 24 sections of 16 blocks.
 *
 * <p>Block prototypes are referenced by id; per-position block state lives in the parallel
 * meta array, so a chunk is exactly two primitive arrays and can be serialised verbatim.</p>
 */
public final class Chunk {

    public static final int SIZE = 16;
    public static final int MIN_Y = -64;
    public static final int MAX_Y = 320;
    public static final int HEIGHT = MAX_Y - MIN_Y;
    public static final int SECTIONS = HEIGHT / 16;
    public static final int VOLUME = SIZE * SIZE * HEIGHT;

    // Format 2: the block registry changed (26.x blocks added), so ids in a format 1 file mean
    // different blocks. Old chunk files are rejected instead of loading as the wrong terrain.
    private static final int FORMAT = 2;

    public final int x;
    public final int z;

    private final short[] blocks = new short[VOLUME];
    private final byte[] meta = new byte[VOLUME];
    private final byte[] skyLight = new byte[VOLUME];
    private final byte[] blockLight = new byte[VOLUME];

    /** Set when a block changed and the renderer must rebuild this chunk's mesh. */
    public volatile boolean dirty = true;
    /** Set once terrain generation and features have run for this chunk. */
    public volatile boolean populated;
    /** Set once the light engine has filled this chunk's light arrays. */
    public volatile boolean lit;
    /** Set when a block change requires the light arrays to be recomputed. */
    public volatile boolean lightDirty = true;
    /**
     * Set when the player changed this chunk, so it has to be written before the world may evict
     * it. {@link #dirty} is about the mesh and is cleared as soon as the mesh is rebuilt.
     */
    public volatile boolean modified;

    public Chunk(int x, int z) {
        this.x = x;
        this.z = z;
    }

    public static long key(int cx, int cz) {
        return ((long) cx & 0xFFFFFFFFL) | (((long) cz & 0xFFFFFFFFL) << 32);
    }

    public static int keyX(long key) {
        return (int) key;
    }

    public static int keyZ(long key) {
        return (int) (key >> 32);
    }

    private static int index(int lx, int y, int lz) {
        return ((lx * SIZE) + lz) * HEIGHT + (y - MIN_Y);
    }

    public static boolean contains(int y) {
        return y >= MIN_Y && y < MAX_Y;
    }

    public int getBlockId(int lx, int y, int lz) {
        if (!contains(y) || lx < 0 || lx >= SIZE || lz < 0 || lz >= SIZE) return 0;
        return blocks[index(lx, y, lz)];
    }

    public void setBlockId(int lx, int y, int lz, int id) {
        if (!contains(y) || lx < 0 || lx >= SIZE || lz < 0 || lz >= SIZE) return;
        blocks[index(lx, y, lz)] = (short) id;
        dirty = true;
    }

    public int getMeta(int lx, int y, int lz) {
        if (!contains(y) || lx < 0 || lx >= SIZE || lz < 0 || lz >= SIZE) return 0;
        return meta[index(lx, y, lz)] & 0xFF;
    }

    public void setMeta(int lx, int y, int lz, int value) {
        if (!contains(y) || lx < 0 || lx >= SIZE || lz < 0 || lz >= SIZE) return;
        meta[index(lx, y, lz)] = (byte) value;
        dirty = true;
    }

    public int getSkyLight(int lx, int y, int lz) {
        if (!contains(y) || lx < 0 || lx >= SIZE || lz < 0 || lz >= SIZE) return 15;
        return skyLight[index(lx, y, lz)] & 0xFF;
    }

    public void setSkyLight(int lx, int y, int lz, int value) {
        if (!contains(y) || lx < 0 || lx >= SIZE || lz < 0 || lz >= SIZE) return;
        skyLight[index(lx, y, lz)] = (byte) value;
    }

    public int getBlockLight(int lx, int y, int lz) {
        if (!contains(y) || lx < 0 || lx >= SIZE || lz < 0 || lz >= SIZE) return 0;
        return blockLight[index(lx, y, lz)] & 0xFF;
    }

    public void setBlockLight(int lx, int y, int lz, int value) {
        if (!contains(y) || lx < 0 || lx >= SIZE || lz < 0 || lz >= SIZE) return;
        blockLight[index(lx, y, lz)] = (byte) value;
    }

    public void clearLight() {
        java.util.Arrays.fill(skyLight, (byte) 0);
        java.util.Arrays.fill(blockLight, (byte) 0);
        lit = false;
    }

    /** Highest non-air block in a column, or {@link #MIN_Y} when the column is empty. */
    public int highestBlockY(int lx, int lz) {
        for (int y = MAX_Y - 1; y >= MIN_Y; y--) {
            if (getBlockId(lx, y, lz) != 0) return y;
        }
        return MIN_Y;
    }

    public boolean isSectionEmpty(int section) {
        int from = MIN_Y + section * 16;
        for (int y = from; y < from + 16; y++) {
            for (int lx = 0; lx < SIZE; lx++) {
                for (int lz = 0; lz < SIZE; lz++) {
                    if (getBlockId(lx, y, lz) != 0) return false;
                }
            }
        }
        return true;
    }

    /**
     * Writes the chunk through a temporary file and renames it into place, so an interrupted
     * write leaves the previous copy intact instead of a truncated file that cannot be read.
     */
    public void write(File file) throws IOException {
        File temporary = new File(file.getPath() + ".tmp");
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(temporary)))) {
            out.writeInt(FORMAT);
            out.writeInt(x);
            out.writeInt(z);
            for (short value : blocks) out.writeShort(value);
            out.write(meta);
        }
        if (!temporary.renameTo(file)) {
            temporary.delete();
            throw new IOException("cannot replace " + file);
        }
    }

    public static Chunk read(File file) throws IOException {
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(new FileInputStream(file)))) {
            if (in.readInt() != FORMAT) return null;
            int cx = in.readInt();
            int cz = in.readInt();
            Chunk chunk = new Chunk(cx, cz);
            for (int i = 0; i < VOLUME; i++) chunk.blocks[i] = in.readShort();
            in.readFully(chunk.meta);
            chunk.populated = true;
            chunk.dirty = true;
            return chunk;
        }
    }
}
