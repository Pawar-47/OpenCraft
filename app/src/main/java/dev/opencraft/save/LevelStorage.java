package dev.opencraft.save;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import dev.opencraft.entity.Player;
import dev.opencraft.item.ItemStack;
import dev.opencraft.item.Items;
import dev.opencraft.world.Chunk;
import dev.opencraft.world.World;

/**
 * Level persistence: one gzip level header plus one gzip file per chunk.
 *
 * <p>The format is versioned so later phases can migrate worlds instead of discarding them.
 * Chunk files are self describing (they carry their own coordinates and format id), which
 * keeps loading tolerant of a partially written directory.</p>
 */
public final class LevelStorage implements World.ChunkSource {

    // Format 2 pairs with the chunk format change: a level written against the old block ids
    // cannot be interpreted, so it is discarded and a fresh world is generated.
    private static final int FORMAT = 2;
    private static final int INVENTORY_MARKER = 0x494E564B;
    private static final String LEVEL_FILE = "level.dat";
    private static final String CHUNK_DIR = "chunks";
    private static final String CHUNK_SUFFIX = ".chunk";

    private final File root;
    private final File chunkDir;

    public LevelStorage(File root) {
        this.root = root;
        this.chunkDir = new File(root, CHUNK_DIR);
        if (!chunkDir.isDirectory() && !chunkDir.mkdirs()) {
            throw new IllegalStateException("cannot create world directory " + chunkDir);
        }
    }

    public File root() {
        return root;
    }

    private File chunkFile(int cx, int cz) {
        return new File(chunkDir, cx + "_" + cz + CHUNK_SUFFIX);
    }

    /**
     * Reads one chunk back from disk, or {@code null} when it was never written — a generated
     * chunk the player never changed is not stored, and the generator reproduces it exactly.
     */
    @Override
    public Chunk readChunk(int cx, int cz) {
        File file = chunkFile(cx, cz);
        if (!file.isFile()) return null;
        try {
            return Chunk.read(file);
        } catch (IOException problem) {
            return null;
        }
    }

    @Override
    public void writeChunk(Chunk chunk) {
        try {
            chunk.write(chunkFile(chunk.x, chunk.z));
        } catch (IOException problem) {
            throw new IllegalStateException("cannot write chunk " + chunk.x + "_" + chunk.z, problem);
        }
    }

    /** @return the saved player, or {@code null} when this directory holds no level yet */
    public Player load(World world) {
        File file = new File(root, LEVEL_FILE);
        if (!file.isFile()) return null;
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(new FileInputStream(file)))) {
            if (in.readInt() != FORMAT) return null;
            long seed = in.readLong();
            world.reseed(seed);
            world.gameTime = in.readLong();

            double x = in.readDouble();
            double y = in.readDouble();
            double z = in.readDouble();
            float yaw = in.readFloat();
            float pitch = in.readFloat();

            // The list names every chunk the level has produced, resident or evicted. They are
            // recorded rather than read: loading a long exploration into memory at start up would
            // cost the same memory the eviction just freed.
            int chunkCount = in.readInt();
            for (int i = 0; i < chunkCount; i++) {
                String name = in.readUTF();
                int[] coordinates = parseChunkName(name);
                if (coordinates == null) continue;
                world.knownChunks().add(Chunk.key(coordinates[0], coordinates[1]));
            }

            Player player = new Player(x, y, z, yaw);
            player.pitch = pitch;
            player.flying = in.readBoolean();
            player.health = in.readFloat();
            player.food = in.readFloat();
            readInventory(in, player);
            return player;
        } catch (IOException e) {
            return null;
        }
    }

    /** @return the chunk coordinates in a stored file name, or {@code null} if it is unreadable */
    private static int[] parseChunkName(String name) {
        if (!name.endsWith(CHUNK_SUFFIX)) return null;
        String body = name.substring(0, name.length() - CHUNK_SUFFIX.length());
        int separator = body.indexOf('_');
        if (separator <= 0) return null;
        try {
            return new int[]{
                    Integer.parseInt(body.substring(0, separator)),
                    Integer.parseInt(body.substring(separator + 1))
            };
        } catch (NumberFormatException problem) {
            return null;
        }
    }

    public void save(World world, Player player) {
        try {
            writeLevel(world, player);
        } catch (IOException e) {
            throw new IllegalStateException("cannot save level", e);
        }
    }

    private void writeLevel(World world, Player player) throws IOException {
        File levelFile = new File(root, LEVEL_FILE);
        // Written through a temporary file and renamed: a save interrupted halfway must not
        // replace a readable level with a truncated one.
        File temporary = new File(root, LEVEL_FILE + ".tmp");

        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(temporary)))) {
            out.writeInt(FORMAT);
            out.writeLong(world.seed);
            out.writeLong(world.gameTime);
            out.writeDouble(player.x);
            out.writeDouble(player.y);
            out.writeDouble(player.z);
            out.writeFloat(player.yaw);
            out.writeFloat(player.pitch);
            // Every chunk the level has produced is listed, not only the resident ones: an evicted
            // chunk already has its own file, and the list is how it is found again on reload.
            out.writeInt(world.knownChunks().size());
            for (long key : world.knownChunks()) {
                out.writeUTF(Chunk.keyX(key) + "_" + Chunk.keyZ(key) + CHUNK_SUFFIX);
            }
            for (Chunk chunk : world.loadedChunks()) {
                writeChunk(chunk);
                chunk.modified = false;
            }
            out.writeBoolean(player.flying);
            out.writeFloat(player.health);
            out.writeFloat(player.food);
            writeInventory(out, player);
        }
        if (!temporary.renameTo(levelFile)) {
            temporary.delete();
            throw new IOException("cannot replace " + levelFile);
        }
    }

    /**
     * The inventory section is written by item key rather than by registration index: item ids are
     * positional, so inserting an item anywhere but the end would silently turn a saved sword into
     * whatever now holds its number. The marker separates this encoding from the older id-based one.
     */
    private static void writeInventory(DataOutputStream out, Player player) throws IOException {
        out.writeInt(INVENTORY_MARKER);
        out.writeInt(player.inventory.selected);
        for (int i = 0; i < dev.opencraft.item.Inventory.MAIN_SIZE; i++) {
            ItemStack stack = player.inventory.get(i);
            Items.Item item = stack == null ? null : Items.get(stack.itemId);
            if (item == null) {
                out.writeByte(0);
                continue;
            }
            out.writeByte(1);
            out.writeUTF(item.key);
            out.writeInt(stack.count);
            out.writeInt(stack.damage);
        }
    }

    private static void readInventory(DataInputStream in, Player player) throws IOException {
        int header = in.readInt();
        if (header != INVENTORY_MARKER) {
            readLegacyInventory(header, in, player);
            return;
        }
        player.inventory.selectSlot(in.readInt());
        for (int i = 0; i < dev.opencraft.item.Inventory.MAIN_SIZE; i++) {
            if (in.readByte() == 0) continue;
            String key = in.readUTF();
            int count = in.readInt();
            int damage = in.readInt();
            Items.Item item = Items.byKey(key);
            if (item == null) continue;
            ItemStack stack = new ItemStack(item.id, count);
            stack.damage = damage;
            player.inventory.set(i, stack);
        }
    }

    /** Reads the earlier id-based section, whose first int is the selected hotbar slot. */
    private static void readLegacyInventory(int selected, DataInputStream in, Player player)
            throws IOException {
        player.inventory.selectSlot(selected);
        for (int i = 0; i < dev.opencraft.item.Inventory.MAIN_SIZE; i++) {
            int itemId = in.readInt();
            if (itemId < 0) continue;
            int count = in.readInt();
            int damage = in.readInt();
            if (Items.get(itemId) == null) continue;
            ItemStack stack = new ItemStack(itemId, count);
            stack.damage = damage;
            player.inventory.set(i, stack);
        }
    }

    /** Creates a fresh level directory for the given seed. */
    public void create(World world) {
        world.reseed(world.seed);
        world.gameTime = 0;
    }
}
