package dev.opencraft.world;

/**
 * Lights a Nether portal: given a clicked obsidian block, search for a hollow obsidian frame of
 * interior size 2x3 up to 4x5 in either axis and fill it with portal blocks.
 *
 * <p>This is the reference behaviour without the corner rule subtleties: a complete obsidian
 * frame with an empty or replaceable interior becomes a portal, and nothing else does.</p>
 */
public final class NetherPortal {

    private NetherPortal() {
    }

    /** @return true when a portal was lit */
    public static boolean light(World world, int x, int y, int z) {
        if (Blocks.get(world.getBlockId(x, y, z)) != Blocks.OBSIDIAN) return false;

        for (int width = 2; width <= 4; width++) {
            for (int height = 3; height <= 5; height++) {
                for (int dx = -width; dx <= 1; dx++) {
                    for (int dy = -height; dy <= 1; dy++) {
                        if (fill(world, x + dx, y + dy, z, width, height, true)) return true;
                        if (fill(world, x, y + dy, z + dx, width, height, false)) return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean fill(World world, int x, int y, int z,
                                int width, int height, boolean alongX) {
        for (int i = -1; i <= width; i++) {
            for (int j = -1; j <= height; j++) {
                int bx = alongX ? x + i : x;
                int bz = alongX ? z : z + i;
                int by = y + j;
                boolean border = i == -1 || i == width || j == -1 || j == height;
                Block block = Blocks.get(world.getBlockId(bx, by, bz));
                if (border) {
                    if (block != Blocks.OBSIDIAN) return false;
                } else if (block.solid || block.liquid) {
                    return false;
                }
            }
        }

        for (int i = 0; i < width; i++) {
            for (int j = 0; j < height; j++) {
                int bx = alongX ? x + i : x;
                int bz = alongX ? z : z + i;
                world.setBlockId(bx, y + j, bz, Blocks.NETHER_PORTAL.id);
            }
        }
        return true;
    }
}
