package dev.opencraft.entity;

import dev.opencraft.item.ItemStack;
import dev.opencraft.world.World;

/**
 * A dropped item: it pops out of a broken block or a dead mob, falls, rests on the ground and
 * is picked up when the player comes close.
 */
public final class ItemEntity {

    private static final double GRAVITY = 24.0;
    private static final int LIFETIME_TICKS = 6000;
    private static final double PICKUP_RANGE = 1.6;

    public final ItemStack stack;
    public double x;
    public double y;
    public double z;
    public double vx;
    public double vy;
    public double vz;
    public int age;
    public boolean dead;

    private boolean onGround;

    public ItemEntity(ItemStack stack, double x, double y, double z,
                      double vx, double vy, double vz) {
        this.stack = stack;
        this.x = x;
        this.y = y;
        this.z = z;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
    }

    public void tick(World world, Player player) {
        if (dead) return;
        age++;
        if (age > LIFETIME_TICKS) {
            dead = true;
            return;
        }
        if (!world.isLoaded((int) Math.floor(x), (int) Math.floor(z))) return;

        vy -= GRAVITY * 0.05;
        if (onGround) {
            vx *= 0.72;
            vz *= 0.72;
            vy = 0;
        }
        x += vx * 0.05;
        y += vy * 0.05;
        z += vz * 0.05;

        int feetY = (int) Math.floor(y - 0.05);
        if (world.getBlock((int) Math.floor(x), feetY, (int) Math.floor(z)).solid) {
            y = feetY + 1.05;
            vy = 0;
            onGround = true;
        }

        double dx = player.x - x;
        double dy = player.eyeY() - (y + 0.2);
        double dz = player.z - z;
        if (dx * dx + dy * dy + dz * dz < PICKUP_RANGE * PICKUP_RANGE) {
            if (player.inventory.add(stack)) {
                dead = true;
            }
        }
    }
}
