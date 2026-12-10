package dev.opencraft.world.gen;

import java.util.Random;

import dev.opencraft.world.Blocks;
import dev.opencraft.world.Chunk;

/**
 * Small surface structures placed during terrain generation: boulders, ruined huts, desert wells
 * and camps.
 *
 * <p>Each structure adapts to the terrain by taking the ground height of its own column, so a
 * hut on a slope sits on a stepped foundation instead of floating. Placement is deterministic
 * per chunk, so the same seed always produces the same structures.</p>
 */
public final class StructureGenerator {

    private static final float CHANCE = 0.08f;

    private StructureGenerator() {
    }

    public static void generate(Chunk chunk, Random random, Biome[] biomes, int[] heights) {
        if (random.nextFloat() > CHANCE) return;

        int lx = 5 + random.nextInt(6);
        int lz = 5 + random.nextInt(6);
        int column = lx * 16 + lz;
        if (heights[column] <= TerrainGenerator.SEA_LEVEL) return;

        int worldX = (chunk.x << 4) + lx;
        int worldZ = (chunk.z << 4) + lz;
        String category = biomes[column].category;

        if (category.equals("desert") || category.equals("mesa")) {
            well(chunk, heights, worldX, worldZ);
        } else if (category.equals("taiga") || category.equals("extreme_hills")) {
            boulder(chunk, heights, worldX, worldZ, random);
        } else if (category.equals("plains")) {
            if (random.nextBoolean()) {
                hut(chunk, heights, worldX, worldZ, random);
            } else {
                camp(chunk, heights, worldX, worldZ, random);
            }
        } else {
            rocks(chunk, heights, worldX, worldZ, random);
        }
    }

    /** A ring of sandstone around a water hole. */
    private static void well(Chunk chunk, int[] heights, int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int ground = ground(chunk, heights, x + dx, z + dz);
                if (ground == Integer.MIN_VALUE) continue;
                if (dx == 0 && dz == 0) {
                    place(chunk, x + dx, ground, z + dz, Blocks.WATER.id);
                } else {
                    place(chunk, x + dx, ground + 1, z + dz, Blocks.SANDSTONE.id);
                }
            }
        }
    }

    /** A pile of mossy cobblestone, wider at the base. */
    private static void boulder(Chunk chunk, int[] heights, int x, int z, Random random) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (Math.abs(dx) == 1 && Math.abs(dz) == 1 && random.nextBoolean()) continue;
                int ground = ground(chunk, heights, x + dx, z + dz);
                if (ground == Integer.MIN_VALUE) continue;
                int block = random.nextFloat() < 0.4f ? Blocks.MOSSY_COBBLESTONE.id : Blocks.COBBLESTONE.id;
                place(chunk, x + dx, ground + 1, z + dz, block);
                if (random.nextFloat() < 0.45f) {
                    place(chunk, x + dx, ground + 2, z + dz, block);
                }
            }
        }
    }

    /** Loose rocks in open country. */
    private static void rocks(Chunk chunk, int[] heights, int x, int z, Random random) {
        for (int i = 0; i < 4; i++) {
            int dx = random.nextInt(3) - 1;
            int dz = random.nextInt(3) - 1;
            int ground = ground(chunk, heights, x + dx, z + dz);
            if (ground == Integer.MIN_VALUE) continue;
            place(chunk, x + dx, ground + 1, z + dz,
                    random.nextBoolean() ? Blocks.COBBLESTONE.id : Blocks.MOSSY_COBBLESTONE.id);
        }
    }

    /** A 5x5 hut with cobblestone walls, a plank floor and a roof, and one doorway. */
    private static void hut(Chunk chunk, int[] heights, int x, int z, Random random) {
        int doorSide = random.nextInt(4);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int ground = ground(chunk, heights, x + dx, z + dz);
                if (ground == Integer.MIN_VALUE) continue;
                place(chunk, x + dx, ground, z + dz, Blocks.COBBLESTONE.id);
                boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                boolean doorway = (doorSide == 0 && dz == -2 && dx == 0)
                        || (doorSide == 1 && dx == 2 && dz == 0)
                        || (doorSide == 2 && dz == 2 && dx == 0)
                        || (doorSide == 3 && dx == -2 && dz == 0);
                if (wall && !doorway) {
                    place(chunk, x + dx, ground + 1, z + dz, Blocks.COBBLESTONE.id);
                    place(chunk, x + dx, ground + 2, z + dz, Blocks.COBBLESTONE.id);
                }
                place(chunk, x + dx, ground + 3, z + dz, Blocks.OAK_PLANKS.id);
            }
        }
        place(chunk, x, ground(chunk, heights, x, z) + 1, z, Blocks.TORCH.id);
    }

    /** Four posts around a campfire. */
    private static void camp(Chunk chunk, int[] heights, int x, int z, Random random) {
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                int ground = ground(chunk, heights, x + dx, z + dz);
                if (ground == Integer.MIN_VALUE) continue;
                place(chunk, x + dx, ground + 1, z + dz, Blocks.OAK_LOG.id);
                place(chunk, x + dx, ground + 2, z + dz, Blocks.OAK_LOG.id);
                place(chunk, x + dx, ground + 3, z + dz, Blocks.OAK_LOG.id);
            }
        }
        int ground = ground(chunk, heights, x, z);
        if (ground == Integer.MIN_VALUE) return;
        place(chunk, x, ground + 1, z, Blocks.CAMPFIRE.id);
        if (random.nextBoolean()) {
            place(chunk, x + 1, ground + 1, z, Blocks.CRAFTING_TABLE.id);
        }
    }

    private static int ground(Chunk chunk, int[] heights, int worldX, int worldZ) {
        int lx = worldX - (chunk.x << 4);
        int lz = worldZ - (chunk.z << 4);
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15) return Integer.MIN_VALUE;
        return heights[lx * 16 + lz];
    }

    private static void place(Chunk chunk, int worldX, int y, int worldZ, int id) {
        int lx = worldX - (chunk.x << 4);
        int lz = worldZ - (chunk.z << 4);
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15) return;
        chunk.setBlockId(lx, y, lz, id);
    }
}
