package dev.opencraft.world;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Signal propagation for redstone wire.
 *
 * <p>A network is the set of wire cells connected to a changed cell. Every cell's power is the
 * strongest of its adjacent sources minus one per wire step, solved by relaxation until nothing
 * changes. Lamps next to a powered wire light up, and the light engine picks that up from the
 * lamp's meta value.</p>
 *
 * <p>Not implemented yet, and recorded as missing: repeaters, comparators, pistons, observers,
 * inventory blocks, quasi connectivity and the reference's update order.</p>
 */
public final class RedstoneEngine {

    private static final int[][] NEIGHBOURS = {
            {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
    };
    private static final int MAX_WIRES = 2048;
    private static final int MAX_PASSES = 16;

    private RedstoneEngine() {
    }

    /** Recomputed the network that touches this cell. */
    public static void update(World world, int x, int y, int z) {
        List<int[]> wires = collect(world, x, y, z);
        if (wires.isEmpty()) {
            refreshLamps(world, x, y, z);
            return;
        }

        for (int pass = 0; pass < MAX_PASSES; pass++) {
            boolean changed = false;
            for (int[] cell : wires) {
                int best = sourceAdjacent(world, cell[0], cell[1], cell[2]);
                for (int[] direction : NEIGHBOURS) {
                    int power = wirePower(world,
                            cell[0] + direction[0], cell[1] + direction[1], cell[2] + direction[2]);
                    if (power - 1 > best) best = power - 1;
                }
                if (best < 0) best = 0;
                if (wirePower(world, cell[0], cell[1], cell[2]) != best) {
                    world.setBlockMeta(cell[0], cell[1], cell[2], best);
                    changed = true;
                }
            }
            if (!changed) break;
        }

        for (int[] cell : wires) {
            refreshLamps(world, cell[0], cell[1], cell[2]);
        }
    }

    /** All wire cells connected to the changed cell, up to a cap. */
    private static List<int[]> collect(World world, int x, int y, int z) {
        List<int[]> wires = new ArrayList<>();
        int[] start = null;

        if (isWire(world, x, y, z)) {
            start = new int[]{x, y, z};
        } else {
            for (int[] direction : NEIGHBOURS) {
                int nx = x + direction[0];
                int ny = y + direction[1];
                int nz = z + direction[2];
                if (isWire(world, nx, ny, nz)) {
                    start = new int[]{nx, ny, nz};
                    break;
                }
            }
        }
        if (start == null) return wires;

        List<int[]> queue = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        queue.add(start);
        seen.add(key(start[0], start[1], start[2]));

        int head = 0;
        while (head < queue.size() && wires.size() < MAX_WIRES) {
            int[] cell = queue.get(head++);
            wires.add(cell);
            for (int[] direction : NEIGHBOURS) {
                int nx = cell[0] + direction[0];
                int ny = cell[1] + direction[1];
                int nz = cell[2] + direction[2];
                if (!isWire(world, nx, ny, nz)) continue;
                if (seen.add(key(nx, ny, nz))) {
                    queue.add(new int[]{nx, ny, nz});
                }
            }
        }
        return wires;
    }

    private static boolean isWire(World world, int x, int y, int z) {
        return Blocks.get(world.getBlockId(x, y, z)) == Blocks.REDSTONE_WIRE;
    }

    private static int wirePower(World world, int x, int y, int z) {
        if (!isWire(world, x, y, z)) return 0;
        return world.getBlockMeta(x, y, z) & 15;
    }

    /** Strongest source directly next to a wire cell. */
    private static int sourceAdjacent(World world, int x, int y, int z) {
        int best = 0;
        for (int[] direction : NEIGHBOURS) {
            int power = sourcePower(world,
                    x + direction[0], y + direction[1], z + direction[2]);
            if (power > best) best = power;
        }
        return best;
    }

    private static int sourcePower(World world, int x, int y, int z) {
        Block block = Blocks.get(world.getBlockId(x, y, z));
        int meta = world.getBlockMeta(x, y, z);
        if (block == Blocks.REDSTONE_BLOCK) return 15;
        if (block == Blocks.REDSTONE_TORCH) return 15;
        if (block == Blocks.LEVER) return (meta & 1) == 1 ? 15 : 0;
        // Every button and pressure plate is a switch whose pressed state is meta bit 0.
        if (block.shape == BlockShape.BUTTON || block.shape == BlockShape.PLATE) {
            return (meta & 1) == 1 ? 15 : 0;
        }
        return 0;
    }

    /** Lights or extinguishes every lamp next to this cell. */
    private static void refreshLamps(World world, int x, int y, int z) {
        for (int[] direction : NEIGHBOURS) {
            int nx = x + direction[0];
            int ny = y + direction[1];
            int nz = z + direction[2];
            if (Blocks.get(world.getBlockId(nx, ny, nz)) != Blocks.REDSTONE_LAMP) continue;
            boolean powered = sourcePower(world, nx, ny, nz) > 0;
            if (!powered) {
                for (int[] around : NEIGHBOURS) {
                    if (wirePower(world, nx + around[0], ny + around[1], nz + around[2]) > 0) {
                        powered = true;
                        break;
                    }
                }
            }
            int wanted = powered ? 1 : 0;
            if ((world.getBlockMeta(nx, ny, nz) & 1) != wanted) {
                world.setBlockMeta(nx, ny, nz, wanted);
            }
        }
    }

    private static long key(int x, int y, int z) {
        return ((long) (x & 0x1FFFFF) << 42) | ((long) (z & 0x1FFFFF) << 21) | (y & 0x1FFFFF);
    }
}
