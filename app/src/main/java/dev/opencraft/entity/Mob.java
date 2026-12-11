package dev.opencraft.entity;

import dev.opencraft.world.Block;
import dev.opencraft.world.BlockGeometry;
import dev.opencraft.world.Blocks;
import dev.opencraft.world.World;

/**
 * A living mob: position, velocity, gravity, block collision and a wander/chase behaviour.
 *
 * <p>Movement reuses the same axis separated resolution as the player, so a mob walks up a
 * slope, falls, and never enters a solid block. Hostiles walk toward the player when close;
 * passives wander. Neither deals damage yet, which is recorded as a gap.</p>
 */
public final class Mob {

    private static final double GRAVITY = 28.0;

    public final MobType type;
    public double x;
    public double y;
    public double z;
    public double vx;
    public double vy;
    public double vz;
    public float yaw;
    public float health;
    public boolean onGround;
    public boolean dead;

    private int wanderTicks;
    private int attackCooldown;
    private double targetX;
    private double targetY;
    private double targetZ;
    private boolean chasing;

    public Mob(MobType type, double x, double y, double z) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = z;
        this.health = type.health;
    }

    public AABB bounds() {
        return new AABB(x - type.width / 2, y, z - type.width / 2,
                x + type.width / 2, y + type.height, z + type.width / 2);
    }

    public void damage(float amount) {
        health -= amount;
        if (health <= 0f) dead = true;
    }

    public void tick(World world, Player player) {
        if (dead) return;
        if (!world.isLoaded((int) Math.floor(x), (int) Math.floor(z))) return;

        wanderTicks--;
        double distanceToPlayer = Math.sqrt((player.x - x) * (player.x - x)
                + (player.y - y) * (player.y - y) + (player.z - z) * (player.z - z));

        chasing = type.hostile && distanceToPlayer < 16.0;
        if (chasing) {
            targetX = player.x;
            targetZ = player.z;
        } else if (wanderTicks <= 0) {
            wanderTicks = 40 + (int) (Math.random() * 90);
            if (Math.random() < 0.3) {
                targetX = x;
                targetZ = z;
            } else {
                targetX = x + (Math.random() * 2 - 1) * 12;
                targetZ = z + (Math.random() * 2 - 1) * 12;
            }
        }

        double dx = targetX - x;
        double dz = targetZ - z;
        double length = Math.sqrt(dx * dx + dz * dz);
        double speed = type.speed * (chasing ? 1.25 : 1.0);
        double wishX = length > 0.2 ? dx / length * speed : 0;
        double wishZ = length > 0.2 ? dz / length * speed : 0;
        if (length > 0.2) {
            yaw = (float) Math.toDegrees(Math.atan2(-wishX, -wishZ));
        }

        vx += (wishX - vx) * 0.35;
        vz += (wishZ - vz) * 0.35;

        if (type.aquatic) {
            swim(world);
            return;
        }

        vy -= GRAVITY * 0.05;
        if (vy < -40) vy = -40;

        int feetY = (int) Math.floor(y);
        boolean inWater = world.isLiquid((int) Math.floor(x), feetY, (int) Math.floor(z));
        if (inWater) {
            vy = Math.min(vy + 30 * 0.05, 2.0);
        }

        onGround = false;
        move(world, vx * 0.05, vy * 0.05, vz * 0.05);

        if (onGround) {
            int aheadX = (int) Math.floor(x + (wishX > 0 ? 0.6 : wishX < 0 ? -0.6 : 0));
            int aheadZ = (int) Math.floor(z + (wishZ > 0 ? 0.6 : wishZ < 0 ? -0.6 : 0));
            if (world.getBlock(aheadX, feetY, aheadZ).solid
                    && !world.getBlock(aheadX, feetY + 1, aheadZ).solid) {
                vy = 7.0;
            }
        }

        attackCooldown--;
        if (chasing && distanceToPlayer < 1.9 && attackCooldown <= 0) {
            attackCooldown = 20;
            player.damage(2f);
            double distance = Math.max(0.2, distanceToPlayer);
            player.vx += (player.x - x) / distance * 4.0;
            player.vz += (player.z - z) / distance * 4.0;
            player.vy = Math.max(player.vy, 3.0);
            player.onGround = false;
        }
    }

    /** Water life swims in three dimensions instead of falling, and only sinks out of water. */
    private void swim(World world) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y + type.height / 2.0);
        int iz = (int) Math.floor(z);
        boolean inWater = world.isLiquid(ix, iy, iz);

        if (inWater) {
            if (wanderTicks <= 0) {
                wanderTicks = 30 + (int) (Math.random() * 80);
                targetY = y + (Math.random() * 2 - 1) * 3;
            }
            vy += (targetY - y) * 0.3 - vy * 0.25;
        } else {
            vy -= GRAVITY * 0.05;
            if (vy < -6.0) vy = -6.0;
        }

        onGround = false;
        move(world, vx * 0.05, vy * 0.05, vz * 0.05);
    }

    private void move(World world, double dx, double dy, double dz) {
        double longest = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
        int steps = (int) Math.ceil(longest / 0.2);
        if (steps <= 0) return;
        double stepX = dx / steps;
        double stepY = dy / steps;
        double stepZ = dz / steps;
        for (int i = 0; i < steps; i++) {
            if (tryAxis(world, stepX, 0, 0)) vx = 0;
            if (tryAxis(world, 0, stepY, 0)) {
                if (stepY < 0) onGround = true;
                vy = 0;
            }
            if (tryAxis(world, 0, 0, stepZ)) vz = 0;
        }
    }

    private boolean tryAxis(World world, double dx, double dy, double dz) {
        AABB moved = bounds().offset(dx, dy, dz);
        if (collides(world, moved)) return true;
        x += dx;
        y += dy;
        z += dz;
        return false;
    }

    /** Reused by {@link #collides} so the physics step does not allocate per block. */
    private final float[] scratch = new float[BlockGeometry.MAX_BOXES * 6];

    private boolean collides(World world, AABB box) {
        int x0 = (int) Math.floor(box.minX + 1e-6);
        int x1 = (int) Math.floor(box.maxX - 1e-6);
        int y0 = (int) Math.floor(box.minY + 1e-6);
        int y1 = (int) Math.floor(box.maxY - 1e-6);
        int z0 = (int) Math.floor(box.minZ + 1e-6);
        int z1 = (int) Math.floor(box.maxZ - 1e-6);
        for (int bx = x0; bx <= x1; bx++) {
            for (int by = y0; by <= y1; by++) {
                for (int bz = z0; bz <= z1; bz++) {
                    Block block = Blocks.get(world.getBlockId(bx, by, bz));
                    if (!block.solid) continue;
                    int count = BlockGeometry.collisionBoxes(block, world.getBlockMeta(bx, by, bz), scratch);
                    for (int i = 0; i < count; i++) {
                        if (BlockGeometry.overlaps(scratch, i, bx, by, bz, box.minX, box.minY,
                                box.minZ, box.maxX, box.maxY, box.maxZ)) return true;
                    }
                }
            }
        }
        return false;
    }
}
