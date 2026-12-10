package dev.opencraft.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.opencraft.item.ItemStack;
import dev.opencraft.item.Items;
import dev.opencraft.world.Block;
import dev.opencraft.world.Blocks;
import dev.opencraft.world.World;

/**
 * Owns the living mobs: ticking, spawning, despawning and the mob cap.
 *
 * <p>Spawn attempts place passive animals on lit grass during the day and hostile mobs on dark
 * ground at night, in a ring around the player, which is the shape of the reference version's
 * spawn cycle without its per-biome weight tables yet.</p>
 */
public final class MobManager {

    private static final int MAX_MOBS = 48;
    private static final int SPAWN_INTERVAL_TICKS = 40;
    private static final int DESPAWN_DISTANCE = 80;

    private final List<Mob> mobs = new ArrayList<>();
    private final List<ItemEntity> items = new ArrayList<>();
    private int spawnCooldown = SPAWN_INTERVAL_TICKS;

    public List<Mob> mobs() {
        return Collections.unmodifiableList(mobs);
    }

    public List<ItemEntity> items() {
        return Collections.unmodifiableList(items);
    }

    public int count() {
        return mobs.size();
    }

    /** Drops a stack into the world at a position, with a small random pop. */
    public ItemEntity spawnItem(ItemStack stack, double x, double y, double z) {
        ItemEntity item = new ItemEntity(stack, x, y, z,
                (Math.random() - 0.5) * 2.0, 2.5 + Math.random(), (Math.random() - 0.5) * 2.0);
        items.add(item);
        return item;
    }

    public void tick(World world, Player player) {
        for (int i = mobs.size() - 1; i >= 0; i--) {
            Mob mob = mobs.get(i);
            mob.tick(world, player);
            double dx = mob.x - player.x;
            double dz = mob.z - player.z;
            if (mob.dead) {
                dropFor(mob);
                mobs.remove(i);
                continue;
            }
            if (dx * dx + dz * dz > DESPAWN_DISTANCE * DESPAWN_DISTANCE) {
                mobs.remove(i);
            }
        }

        for (int i = items.size() - 1; i >= 0; i--) {
            ItemEntity item = items.get(i);
            item.tick(world, player);
            if (item.dead) items.remove(i);
        }

        if (--spawnCooldown > 0) return;
        spawnCooldown = SPAWN_INTERVAL_TICKS;
        attemptSpawn(world, player);
    }

    private void dropFor(Mob mob) {
        Items.Item drop = Items.byKey(mob.type.dropItem);
        if (drop == null) return;
        spawnItem(new ItemStack(drop.id, mob.type.dropCount), mob.x, mob.y + 0.5, mob.z);
    }

    /** Places a mob on the highest solid block of a column. */
    public Mob spawn(MobType type, World world, int x, int z) {
        int surface = surfaceY(world, x, z);
        if (surface == Integer.MIN_VALUE) return null;
        Mob mob = new Mob(type, x + 0.5, surface + 1.0, z + 0.5);
        mobs.add(mob);
        return mob;
    }

    public void clear() {
        mobs.clear();
        items.clear();
    }

    private void attemptSpawn(World world, Player player) {
        if (mobs.size() >= MAX_MOBS) return;

        // A share of the attempts goes to water life, which needs a water body rather than a
        // dry surface. It is tried first so a spawn near a river or ocean is not wasted on land.
        if (Math.random() < 0.4 && spawnAquatic(world, player)) return;

        boolean night = !world.isDay();
        MobType type = night ? randomOf(MobType.hostiles()) : randomOf(MobType.passives());
        if (type == null) return;

        for (int attempt = 0; attempt < 8; attempt++) {
            int x = (int) player.x + (int) (Math.random() * 48) - 24;
            int z = (int) player.z + (int) (Math.random() * 48) - 24;
            if (!world.isLoaded(x, z)) continue;

            int surface = surfaceY(world, x, z);
            if (surface == Integer.MIN_VALUE) continue;

            Block ground = world.getBlock(x, surface, z);
            if (!ground.solid) continue;
            if (world.getBlock(x, surface + 1, z).solid) continue;

            int blockLight = world.blockLightAt(x, surface + 1, z);
            int skyLight = world.skyLightAt(x, surface + 1, z);
            boolean darkEnough = blockLight <= 7 && (!world.isDay() || skyLight < 8);
            if (type.hostile && !darkEnough) continue;
            if (!type.hostile && blockLight > 7) continue;

            spawn(type, world, x, z);
            return;
        }
    }

    /** Places a water mob just under the surface of a water column. */
    private boolean spawnAquatic(World world, Player player) {
        MobType type = randomOf(MobType.aquatics());
        if (type == null) return false;
        for (int attempt = 0; attempt < 8; attempt++) {
            int x = (int) player.x + (int) (Math.random() * 32) - 16;
            int z = (int) player.z + (int) (Math.random() * 32) - 16;
            if (!world.isLoaded(x, z)) continue;
            int surface = waterTop(world, x, z);
            if (surface == Integer.MIN_VALUE) continue;
            if (world.getBlockId(x, surface - 1, z) != Blocks.WATER.id) continue;
            mobs.add(new Mob(type, x + 0.5, surface - 0.7, z + 0.5));
            return true;
        }
        return false;
    }

    /** The topmost water cell of a column that has air above it, or {@code MIN_VALUE}. */
    private static int waterTop(World world, int x, int z) {
        for (int y = dev.opencraft.world.gen.TerrainGenerator.SEA_LEVEL + 2; y > -60; y--) {
            if (world.getBlockId(x, y, z) == Blocks.WATER.id
                    && world.getBlockId(x, y + 1, z) == Blocks.AIR.id) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static MobType randomOf(List<MobType> types) {
        if (types.isEmpty()) return null;
        return types.get((int) (Math.random() * types.size()));
    }

    private static int surfaceY(World world, int x, int z) {
        for (int y = 200; y > -60; y--) {
            // Loaded-only block access: spawning must never generate terrain.
            if (Blocks.get(world.getBlockId(x, y, z)).solid) return y;
        }
        return Integer.MIN_VALUE;
    }
}
