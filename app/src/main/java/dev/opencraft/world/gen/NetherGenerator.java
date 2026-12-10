package dev.opencraft.world.gen;

import java.util.Random;

import dev.opencraft.world.Blocks;
import dev.opencraft.world.Chunk;

/**
 * The Nether: a roofed cave world with a lava sea, five biomes, nether ores and glowstone.
 *
 * <p>Build range 0..127 like the reference, with bedrock at both ends and below zero filled
 * so nothing can fall out of the world. Caverns are carved from 3D noise, everything below the
 * lava level that is open becomes lava, and the biome decides the surface materials.</p>
 */
public final class NetherGenerator implements ChunkGenerator {

    public static final int LAVA_LEVEL = 32;
    public static final int CEILING = 127;

    private final Noise caves;
    private final Noise biomes;
    private final Noise detail;

    public NetherGenerator(long seed) {
        this.caves = new Noise(seed * 7919L + 17);
        this.biomes = new Noise(seed * 104729L + 29);
        this.detail = new Noise(seed * 1299709L + 41);
    }

    @Override
    public Biome biomeAt(int x, int z) {
        double value = biomes.fbm2(x * 0.0042, z * 0.0042, 2, 2.0, 0.5);
        if (value < -0.45) return Biomes.SOUL_SAND_VALLEY;
        if (value < -0.15) return Biomes.CRIMSON_FOREST;
        if (value < 0.15) return Biomes.NETHER_WASTES;
        if (value < 0.45) return Biomes.WARPED_FOREST;
        return Biomes.BASALT_DELTAS;
    }

    @Override
    public int surfaceHeight(int x, int z) {
        // A fixed reference height: portal arrival scans the generated column instead,
        // because the Nether has a ceiling that a downward scan would hit first.
        return LAVA_LEVEL + 24;
    }

    @Override
    public void generate(Chunk chunk) {
        Random random = new Random(((long) chunk.x * 341873128712L + (long) chunk.z * 132897987541L) ^ 7919L);

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int worldX = (chunk.x << 4) + lx;
                int worldZ = (chunk.z << 4) + lz;
                Biome biome = biomeAt(worldX, worldZ);
                column(chunk, lx, lz, worldX, worldZ, biome);
            }
        }

        carve(chunk);
        fillLava(chunk);
        ores(chunk, random);
        decorate(chunk, random);
    }

    private void column(Chunk chunk, int lx, int lz, int worldX, int worldZ, Biome biome) {
        // The patch value depends only on the column, so it is sampled once instead of for
        // every level of the Y loop.
        double patch = detail.fbm2(worldX * 0.06, worldZ * 0.06, 2, 2.0, 0.5);
        for (int y = Chunk.MIN_Y; y <= CEILING; y++) {
            int id;
            if (y < 0) {
                id = Blocks.BEDROCK.id;
            } else if (y == 0 || y == CEILING) {
                id = Blocks.BEDROCK.id;
            } else if (y <= 3 && detail.noise2(worldX * 0.4, worldZ * 0.4) > 0.0) {
                id = Blocks.MAGMA_BLOCK.id;
            } else {
                id = Blocks.NETHERRACK.id;
                if (y > 40 && y < 110 && patch > 0.35) {
                    // Biome surface patches sit on top of the netherrack.
                    id = surfaceBlock(biome);
                }
            }
            chunk.setBlockId(lx, y, lz, id);
        }
    }

    private static int surfaceBlock(Biome biome) {
        if (biome == Biomes.SOUL_SAND_VALLEY) return Blocks.SOUL_SAND.id;
        if (biome == Biomes.CRIMSON_FOREST) return Blocks.NETHER_WART_BLOCK.id;
        if (biome == Biomes.WARPED_FOREST) return Blocks.WARPED_STEM.id;
        if (biome == Biomes.BASALT_DELTAS) return Blocks.BASALT.id;
        return Blocks.NETHERRACK.id;
    }

    /** Carves the cavern system, which is what makes the Nether a cave world rather than rock. */
    private void carve(Chunk chunk) {
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int worldX = (chunk.x << 4) + lx;
                int worldZ = (chunk.z << 4) + lz;
                for (int y = 4; y < CEILING - 3; y += 2) {
                    double a = caves.noise3(worldX * 0.026, y * 0.06, worldZ * 0.026);
                    double b = caves.noise3(worldX * 0.017 + 41, y * 0.05 + 17, worldZ * 0.017 + 7);
                    boolean cavern = Math.abs(a) < 0.12 || Math.abs(b) < 0.09;
                    if (a > 0.62 && y < 90) cavern = true;
                    if (!cavern) continue;
                    clear(chunk, lx, y, lz);
                    clear(chunk, lx, y + 1, lz);
                }
            }
        }
    }

    private static void clear(Chunk chunk, int lx, int y, int lz) {
        if (y <= 0 || y >= CEILING) return;
        int id = chunk.getBlockId(lx, y, lz);
        if (id == Blocks.BEDROCK.id) return;
        chunk.setBlockId(lx, y, lz, Blocks.AIR.id);
    }

    /** Everything open at or below the lava level becomes the lava sea. */
    private void fillLava(Chunk chunk) {
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                for (int y = 1; y <= LAVA_LEVEL; y++) {
                    if (chunk.getBlockId(lx, y, lz) == Blocks.AIR.id) {
                        chunk.setBlockId(lx, y, lz, Blocks.LAVA.id);
                    }
                }
            }
        }
    }

    private void ores(Chunk chunk, Random random) {
        vein(chunk, random, Blocks.NETHER_QUARTZ_ORE.id, 16, 8, 120, 9);
        vein(chunk, random, Blocks.NETHER_GOLD_ORE.id, 12, 8, 120, 8);
        vein(chunk, random, Blocks.ANCIENT_DEBRIS.id, 2, 8, 24, 3);
        vein(chunk, random, Blocks.MAGMA_BLOCK.id, 8, 8, 60, 12);
        vein(chunk, random, Blocks.BLACKSTONE.id, 6, 8, 90, 16);
    }

    private void vein(Chunk chunk, Random random, int id, int count, int minY, int maxY, int size) {
        for (int i = 0; i < count; i++) {
            int x = random.nextInt(16);
            int y = minY + random.nextInt(Math.max(1, maxY - minY));
            int z = random.nextInt(16);
            for (int step = 0; step < size; step++) {
                int bx = x + random.nextInt(3) - 1;
                int by = y + random.nextInt(3) - 1;
                int bz = z + random.nextInt(3) - 1;
                if (by < 1 || by >= CEILING) continue;
                if (chunk.getBlockId(bx, by, bz) == Blocks.NETHERRACK.id) {
                    chunk.setBlockId(bx, by, bz, id);
                }
            }
        }
    }

    /** Glowstone clusters on the ceiling and lava-lit mushrooms on the floor. */
    private void decorate(Chunk chunk, Random random) {
        for (int attempt = 0; attempt < 6; attempt++) {
            int lx = random.nextInt(16);
            int lz = random.nextInt(16);
            int top = CEILING - 2;
            for (int y = top; y > 60; y--) {
                if (chunk.getBlockId(lx, y, lz) == Blocks.AIR.id
                        && chunk.getBlockId(lx, y + 1, lz) == Blocks.NETHERRACK.id) {
                    for (int i = 0; i < 3; i++) {
                        chunk.setBlockId(lx, y - i, lz, Blocks.GLOWSTONE.id);
                    }
                    break;
                }
            }
        }
        for (int attempt = 0; attempt < 8; attempt++) {
            int lx = random.nextInt(16);
            int lz = random.nextInt(16);
            for (int y = 40; y < CEILING - 4; y++) {
                if (chunk.getBlockId(lx, y, lz) == Blocks.AIR.id
                        && Blocks.get(chunk.getBlockId(lx, y - 1, lz)).solid
                        && chunk.getBlockId(lx, y - 1, lz) != Blocks.LAVA.id) {
                    chunk.setBlockId(lx, y, lz, Blocks.FIRE.id);
                    break;
                }
            }
        }
    }
}
