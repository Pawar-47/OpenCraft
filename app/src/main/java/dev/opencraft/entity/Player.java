package dev.opencraft.entity;

import dev.opencraft.item.Inventory;
import dev.opencraft.world.Block;
import dev.opencraft.world.BlockGeometry;
import dev.opencraft.world.Blocks;
import dev.opencraft.world.World;

/**
 * The player entity: collision box, movement, swimming, flying, sneaking and inventory.
 *
 * <p>Movement is simulated at the reference version's 20 ticks per second, with axis separated
 * collision resolution against the block grid so sliding along walls behaves as expected.</p>
 */
public final class Player {

    public static final double WIDTH = 0.6;
    public static final double HEIGHT = 1.8;
    public static final double EYE_HEIGHT = 1.62;
    public static final double GRAVITY = 32.0;
    public static final float MAX_HEALTH = 20f;
    public static final float MAX_FOOD = 20f;

    public double x;
    public double y;
    public double z;
    public double vx;
    public double vy;
    public double vz;

    /** Degrees. 0 looks toward -Z, +90 toward -X, matching the renderer's view matrix. */
    public float yaw;
    /** Degrees, positive up, clamped to [-89, 89]. */
    public float pitch;

    /** State at the start of the current tick, for render interpolation only. */
    public double prevX;
    public double prevY;
    public double prevZ;
    public float prevYaw;
    public float prevPitch;

    public boolean onGround;
    public boolean inWater;
    public boolean flying;
    public boolean sneaking;
    public boolean sprinting;

    /** Inputs in the range [-1,1] and booleans, written by the touch controls each frame. */
    public float inputForward;
    public float inputStrafe;
    public boolean inputJump;
    public boolean inputSneak;
    public boolean inputSprint;

    public float health = MAX_HEALTH;
    public float food = MAX_FOOD;
    /** Ticks spent standing inside a Nether portal; travel happens at 40. */
    public int portalTicks;

    public final Inventory inventory = new Inventory();

    /** Where this player respawns after dying. */
    public double spawnX;
    public double spawnY;
    public double spawnZ;

    public Player(double x, double y, double z, float yaw) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.spawnX = x;
        this.spawnY = y;
        this.spawnZ = z;
        syncPrevious();
    }

    /** Copies the current state to the previous state, so a jump in position is not interpolated. */
    public void syncPrevious() {
        prevX = x;
        prevY = y;
        prevZ = z;
        prevYaw = yaw;
        prevPitch = pitch;
    }

    /** Eye offset above the feet, which shrinks slightly while sneaking. */
    public double eyeOffset() {
        return sneaking ? EYE_HEIGHT - 0.08 : EYE_HEIGHT;
    }

    public void setSpawn(double x, double y, double z) {
        spawnX = x;
        spawnY = y;
        spawnZ = z;
    }

    /** Returns to the spawn point with full health and hunger. Items are lost, as without keepInventory. */
    public void respawn(World world) {
        health = MAX_HEALTH;
        food = MAX_FOOD;
        x = spawnX;
        y = spawnY;
        z = spawnZ;
        vx = 0;
        vy = 0;
        vz = 0;
        flying = false;
        onGround = false;
        inventory.clear();
        moveToSurface(world);
    }

    public double eyeX() {
        return x;
    }

    public double eyeY() {
        return y + eyeOffset();
    }

    public double eyeZ() {
        return z;
    }

    public AABB bounds() {
        return new AABB(x - WIDTH / 2, y, z - WIDTH / 2, x + WIDTH / 2, y + HEIGHT, z + WIDTH / 2);
    }

    public void toggleFlying() {
        flying = !flying;
        if (flying) vy = 0;
    }

    public void damage(float amount) {
        health = Math.max(0f, health - amount);
    }

    public void heal(float amount) {
        health = Math.min(MAX_HEALTH, health + amount);
    }

    /** Advance one tick of 1/20 second. */
    public void tick(World world) {
        final double dt = 0.05;
        syncPrevious();

        // Never simulate against a column that is not loaded: the renderer streams chunks and
        // the player would otherwise fall through the world or generate chunks mid-tick.
        if (!world.isLoaded((int) Math.floor(x), (int) Math.floor(z))) {
            return;
        }

        int feetX = (int) Math.floor(x);
        int feetY = (int) Math.floor(y + 0.1);
        int feetZ = (int) Math.floor(z);
        Block feetBlock = Blocks.get(world.getBlockId(feetX, feetY, feetZ));
        Block headBlock = Blocks.get(world.getBlockId(feetX, feetY + 1, feetZ));
        inWater = feetBlock == Blocks.WATER;
        if (feetBlock == Blocks.NETHER_PORTAL || headBlock == Blocks.NETHER_PORTAL) {
            portalTicks++;
        } else {
            portalTicks = 0;
        }
        sneaking = inputSneak && !flying;
        sprinting = inputSprint && inputForward > 0.1f;

        double forward = inputForward;
        double strafe = inputStrafe;
        double magnitude = Math.sqrt(forward * forward + strafe * strafe);
        if (magnitude > 1.0) {
            forward /= magnitude;
            strafe /= magnitude;
        }

        double yawRad = Math.toRadians(yaw);
        double sin = Math.sin(yawRad);
        double cos = Math.cos(yawRad);
        double wishX = -sin * forward + cos * strafe;
        double wishZ = -cos * forward - sin * strafe;

        double speed;
        if (flying) {
            speed = sprinting ? 21.6 : 10.9;
        } else if (sneaking) {
            speed = 1.31;
        } else if (inWater) {
            speed = 2.2;
        } else {
            speed = sprinting ? 5.61 : 4.32;
        }

        double blend = Math.min(1.0, (onGround || flying ? 14.0 : inWater ? 6.0 : 4.0) * dt);
        vx += (wishX * speed - vx) * blend;
        vz += (wishZ * speed - vz) * blend;

        if (flying) {
            double targetVy = inputJump ? 8.0 : inputSneak ? -8.0 : 0.0;
            vy += (targetVy - vy) * Math.min(1.0, 10.0 * dt);
        } else if (inWater) {
            vy -= 6.0 * dt;
            if (inputJump) vy = 3.2;
            if (vy < -3.0) vy = -3.0;
        } else {
            vy -= GRAVITY * dt;
            if (inputJump && onGround) vy = 9.0;
            if (vy < -60.0) vy = -60.0;
        }

        onGround = false;
        move(world, vx * dt, vy * dt, vz * dt);
        unstick(world);

        if (x < -3.0e7) x = -3.0e7;
        if (x > 3.0e7) x = 3.0e7;
        if (z < -3.0e7) z = -3.0e7;
        if (z > 3.0e7) z = 3.0e7;
        if (y < -128) {
            y = -128;
            vy = 0;
        }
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
                    // Shaped blocks fill only part of their cell, and an open trapdoor or gate
                    // fills a different part, so the boxes come from the block's geometry.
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

    /**
     * If the player ends up inside a solid block (a bad save, a teleport, a block placed on
     * them), lift them out. Vanilla pushes the body out of a block; without this, the camera
     * sits inside terrain and every surrounding face is culled, which looks like a grey wall.
     */
    private void unstick(World world) {
        int headY = (int) Math.floor(y + EYE_HEIGHT);
        int feetY = (int) Math.floor(y + 0.1);
        for (int by = feetY; by <= headY; by++) {
            Block atBody = Blocks.get(world.getBlockId((int) Math.floor(x), by, (int) Math.floor(z)));
            if (!atBody.solid) continue;
            for (int step = 0; step < 4; step++) {
                y += 1.0;
                if (!Blocks.get(world.getBlockId((int) Math.floor(x),
                        (int) Math.floor(y + 0.1), (int) Math.floor(z))).solid
                        && !Blocks.get(world.getBlockId((int) Math.floor(x),
                        (int) Math.floor(y + EYE_HEIGHT), (int) Math.floor(z))).solid) {
                    vy = 0;
                    return;
                }
            }
        }
    }

    /** Places the player on the highest solid block in a column. */
    public void moveToSurface(World world) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        for (int y = 300; y > -64; y--) {
            if (Blocks.get(world.blockIdAt(ix, y, iz)).solid) {
                this.y = y + 1.05;
                vy = 0;
                onGround = true;
                // A teleport or respawn must not be interpolated across the whole distance.
                syncPrevious();
                return;
            }
        }
        syncPrevious();
    }
}
