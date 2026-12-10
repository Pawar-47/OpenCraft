package dev.opencraft.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.opencraft.world.Block;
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
    private int spawnCooldown = SPAWN_INTERVAL_TICKS;

    public List<Mob> mobs() {
        return Collections.unmodifiableList(mobs);
    }

    public int count() {
        return mobs.size();
    }

    public void tick(World world, Player player) {
        for (int i = mobs.size() - 1; i >= 0; i--) {
            Mob mob = mobs.get(i);
            mob.tick(world, player);
            double dx = mob.x - player.x;
            double dz = mob.z - player.z;
            if (mob.dead || dx * dx + dz * dz > DESPAWN_DISTANCE * DESPAWN_DISTANCE) {
                mobs.remove(i);
            }
        }

        if (--spawnCooldown > 0) return;
        spawnCooldown = SPAWN_INTERVAL_TICKS;
        attemptSpawn(world, player);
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
    }

    private void attemptSpawn(World world, Player player) {
        if (mobs.size() >= MAX_MOBS) return;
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

    private static MobType randomOf(List<MobType> types) {
        if (types.isEmpty()) return null;
        return types.get((int) (Math.random() * types.size()));
    }

    private static int surfaceY(World world, int x, int z) {
        for (int y = 200; y > -60; y--) {
            if (world.getBlock(x, y, z).solid) return y;
        }
        return Integer.MIN_VALUE;
    }
}
