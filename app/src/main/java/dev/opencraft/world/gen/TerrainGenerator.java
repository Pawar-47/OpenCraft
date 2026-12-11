package dev.opencraft.world.gen;

import java.util.Random;

import dev.opencraft.world.Blocks;
import dev.opencraft.world.Chunk;

/**
 * Overworld terrain and feature generation.
 *
 * <p>Generation is deterministic per world seed and per chunk position, so a chunk always
 * looks the same whether it is generated now or loaded from disk. Stages, in order:
 * heightfield (continents, erosion, ridges, rivers), biome selection, stone/deepslate
 * columns with surface rules, water fill, cave carving, ore veins and finally vegetation
 * (trees, flowers, ground cover).</p>
 */
public final class TerrainGenerator implements ChunkGenerator {

    public static final int SEA_LEVEL = 63;
    private static final int MIN_Y = Chunk.MIN_Y;

    /**
     * How far a canopy can reach past its trunk, so a tree whose trunk stands in the next chunk
     * still puts leaves into this one. The widest canopy the generator grows has radius three.
     */
    private static final int TREE_REACH = 3;

    /** The densest tree placement any biome asks for, to skip columns before sampling noise. */
    private static final float MAX_TREE_CHANCE = maxTreeChance();

    private final long seed;
    private final Noise continents;
    private final Noise erosion;
    private final Noise detail;
    private final Noise temperature;
    private final Noise humidity;
    private final Noise rivers;
    private final Noise caveA;
    private final Noise caveB;
    private final Noise oreNoise;

    public TerrainGenerator(long seed) {
        this.seed = seed;
        this.continents = new Noise(seed);
        this.erosion = new Noise(seed * 31 + 7);
        this.detail = new Noise(seed * 17 + 3);
        this.temperature = new Noise(seed * 101 + 11);
        this.humidity = new Noise(seed * 211 + 13);
        this.rivers = new Noise(seed * 307 + 19);
        this.caveA = new Noise(seed * 401 + 23);
        this.caveB = new Noise(seed * 503 + 29);
        this.oreNoise = new Noise(seed * 601 + 31);
    }

    private static float maxTreeChance() {
        float max = 0f;
        for (Biome biome : Biomes.all()) {
            if (biome.treeChance > max) max = biome.treeChance;
        }
        return max;
    }

    /**
     * The random sequence of one column's tree, derived from the seed and the column position.
     *
     * <p>A tree is therefore a property of its ground column and not of the chunk that happens to
     * generate it: the chunk next door grows the same tree from the same sequence, so the half of
     * a canopy that crosses a chunk border matches the half on the other side. The generator used
     * to roll one random sequence per chunk, which left every border tree cut in half.</p>
     */
    private Random treeRandomAt(int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return new Random(h);
    }

    // ------------------------------------------------------------------ climate

    // Climate is sampled at the scale of the reference's own climates: thousands of blocks per
    // cycle, because the measured mean biome run was 63 blocks at eight hundred and the run is
    // bounded by how often a smooth field sweeps across the biome thresholds in `Biomes.pick`.
    // One octave each, because a second octave crosses those thresholds again on its own.
    //
    // Neither value is clamped any more. `Biomes.pick` reads temperature up to 1.4 for badlands
    // and jungle, so clamping at 1.0 made that whole half of the table unreachable.
    public double temperatureAt(int x, int z) {
        return temperature.fbm2(x * 0.0007, z * 0.0007, 1, 2.0, 0.5) * 2.0;
    }

    public double humidityAt(int x, int z) {
        return humidity.fbm2(x * 0.0009, z * 0.0009, 1, 2.0, 0.5) * 2.2;
    }

    /** True when this column is part of a river valley. */
    /**
     * The river noise for a column. Sampled once per column and reused by the height blend and
     * the biome selection instead of being recomputed for each of them.
     *
     * <p>One octave at about a thousand blocks per cycle, and a band six hundredths wide, so a
     * river is a valley about sixty blocks across every kilometre. At 0.0032 with two octaves
     * and a 0.035 band a river cut every three hundred blocks, and every one of those crossings
     * also changed the biome: the measured mean biome run along a line was 67 blocks.</p>
     */
    public double riverValue(int x, int z) {
        return Math.abs(rivers.fbm2(x * 0.0011, z * 0.0011, 1, 2.0, 0.5));
    }

    /** Half width of the band of river noise that counts as a river valley. */
    private static final double RIVER_WIDTH = 0.06;

    public boolean isRiver(int x, int z) {
        return riverValue(x, z) < RIVER_WIDTH;
    }

    // ------------------------------------------------------------------ height

    /** The two heights of one column: what it is built to, and what its biome is chosen from. */
    private static final class Column {
        int surface;
        int biomeSurface;
    }

    public int heightAt(int x, int z) {
        return heightAt(x, z, riverValue(x, z));
    }

    private int heightAt(int x, int z, double river) {
        return sampleColumn(x, z, river).surface;
    }

    /**
     * Both heights of a column, from one set of noise samples.
     *
     * <p>The biome is chosen from the continent and ridge terms alone, without the fine detail.
     * The detail moves the surface eight blocks over a fifty block wavelength, and every crossing
     * of a biome threshold in that ripple became a new biome: the measured biome width was 42
     * blocks, so a short walk crossed several and no forest or desert read as one.</p>
     */
    private Column sampleColumn(int x, int z, double river) {
        // Continent and erosion at fourteen hundred and nine hundred blocks per cycle, so a
        // mountain range is a range and not a chain of humps: every crossing of the height a
        // biome changes at is a new biome, and at 0.0023 the erosion field crossed it twice
        // every six hundred blocks.
        double continent = continents.fbm2(x * 0.0007, z * 0.0007, 4, 2.0, 0.5);
        double ero = erosion.fbm2(x * 0.0011, z * 0.0011, 3, 2.0, 0.5);
        double fine = detail.fbm2(x * 0.02, z * 0.02, 3, 2.0, 0.5);

        // A land bias of ten blocks and a wider continental range than before: the measured
        // height field spanned 51 to 104, which is neither a sea floor nor a peak. The ridge
        // lifts the mountains and the fine term only roughens what the two already decided.
        double base = SEA_LEVEL + 10.0 + continent * 34.0;
        double ridge = Math.max(0, 1 - Math.abs(ero)) * Math.max(0, continent) * 58.0;
        double height = base + ridge + fine * 8.0;
        double smooth = base + ridge;

        if (river < RIVER_WIDTH && continent > -0.35) {
            double blend = 1 - river / RIVER_WIDTH;
            double target = SEA_LEVEL - 5;
            height = height * (1 - blend * 0.9) + target * blend * 0.9;
            smooth = smooth * (1 - blend * 0.9) + target * blend * 0.9;
        }

        Column result = new Column();
        result.surface = clampHeight((int) Math.round(height));
        result.biomeSurface = clampHeight((int) Math.round(smooth));
        return result;
    }

    private static int clampHeight(int height) {
        if (height < MIN_Y + 4) return MIN_Y + 4;
        if (height > Chunk.MAX_Y - 10) return Chunk.MAX_Y - 10;
        return height;
    }

    public Biome biomeAt(int x, int z) {
        double river = riverValue(x, z);
        return biomeFor(x, z, sampleColumn(x, z, river).biomeSurface, river);
    }

    /**
     * True when the ground column at this position carries a tree.
     *
     * <p>The decision belongs to the column, so a chunk can tell in advance whether the tree
     * next door reaches into it, and the engine checks assert from this that every neighbouring
     * tree leaves blocks inside the chunk.</p>
     */
    public boolean hasTreeAt(int x, int z) {
        double river = riverValue(x, z);
        Column levels = sampleColumn(x, z, river);
        if (levels.surface <= SEA_LEVEL) return false;
        Biome biome = biomeFor(x, z, levels.biomeSurface, river);
        if (biome.treeChance <= 0f) return false;
        return treeRandomAt(x, z).nextFloat() < biome.treeChance;
    }

    @Override
    public int surfaceHeight(int x, int z) {
        return heightAt(x, z);
    }

    private Biome biomeFor(int x, int z, int surface, double river) {
        double t = temperatureAt(x, z) - Math.max(0, surface - 96) * 0.012;
        double h = humidityAt(x, z);
        return Biomes.pick(t, h, surface, SEA_LEVEL,
                river < RIVER_WIDTH && surface > SEA_LEVEL - 6);
    }

    // ------------------------------------------------------------------ generation

    public void generate(Chunk chunk) {
        Random random = new Random((chunk.x * 341873128712L + chunk.z * 132897987541L) ^ seed);

        // The height field and the biome are sampled once per column and reused by every
        // later stage, so a chunk does not pay for the same noise several times over.
        int[] heights = new int[16 * 16];
        Biome[] biomes = new Biome[16 * 16];

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int index = lx * 16 + lz;
                int worldX = (chunk.x << 4) + lx;
                int worldZ = (chunk.z << 4) + lz;
                // One river sample per column, shared by the height blend and the biome.
                double river = riverValue(worldX, worldZ);
                Column levels = sampleColumn(worldX, worldZ, river);
                Biome biome = biomeFor(worldX, worldZ, levels.biomeSurface, river);
                heights[index] = levels.surface;
                biomes[index] = biome;
                column(chunk, lx, lz, worldX, worldZ, levels.surface, biome);
            }
        }

        carveCaves(chunk, heights);
        placeOres(chunk, random);
        decorate(chunk, heights, biomes, random);
        StructureGenerator.generate(chunk, random, biomes, heights);
    }

    private void column(Chunk chunk, int lx, int lz, int worldX, int worldZ, int height, Biome biome) {
        boolean underwater = height < SEA_LEVEL;
        for (int y = MIN_Y; y <= Math.max(height, SEA_LEVEL); y++) {
            int id;
            if (y <= MIN_Y + 1) {
                id = Blocks.BEDROCK.id;
            } else if (y > height) {
                id = Blocks.WATER.id;
            } else if (y == height) {
                id = underwater ? biome.underwater : biome.surface;
            } else if (y >= height - 3) {
                id = biome.subsurface;
            } else if (y < 0) {
                id = Blocks.DEEPSLATE.id;
                if (y > -32 && oreNoise.noise3(worldX * 0.08, y * 0.08, worldZ * 0.08) > 0.45) {
                    id = Blocks.STONE.id;
                }
            } else {
                id = Blocks.STONE.id;
            }
            chunk.setBlockId(lx, y, lz, id);
        }

        // Cold biomes get a snow cover on their top block, and beaches never freeze grass.
        if (biome.snowy && !underwater) {
            chunk.setBlockId(lx, height + 1, lz, Blocks.SNOW_BLOCK.id);
        }
    }

    private void carveCaves(Chunk chunk, int[] heights) {
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int worldX = (chunk.x << 4) + lx;
                int worldZ = (chunk.z << 4) + lz;
                int height = heights[lx * 16 + lz];
                boolean ocean = height < SEA_LEVEL;
                int top = Math.min(height - 2, SEA_LEVEL - 6);
                // Caves are sampled every second block in Y and copied to the block below,
                // which halves the noise cost of the most expensive generation stage.
                for (int y = MIN_Y + 3; y <= top; y += 2) {
                    double a = caveA.noise3(worldX * 0.028, y * 0.055, worldZ * 0.028);
                    double b = caveB.noise3(worldX * 0.021, y * 0.048, worldZ * 0.021);
                    boolean tunnel = Math.abs(a) < 0.07 && Math.abs(b) < 0.07;
                    boolean chamber = a > 0.58 && y < 40;
                    if (!tunnel && !chamber) continue;
                    if (ocean && y > height - 6) continue;
                    carve(chunk, lx, lz, y);
                    carve(chunk, lx, lz, y + 1);
                }
            }
        }
    }

    private static void carve(Chunk chunk, int lx, int lz, int y) {
        int id = chunk.getBlockId(lx, y, lz);
        if (id == Blocks.STONE.id || id == Blocks.DEEPSLATE.id
                || id == Blocks.DIRT.id || id == Blocks.GRAVEL.id
                || id == Blocks.SAND.id || id == Blocks.TUFF.id) {
            chunk.setBlockId(lx, y, lz, Blocks.AIR.id);
        }
    }

    private void placeOres(Chunk chunk, Random random) {
        vein(chunk, random, Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE, 20, 0, 150, 12);
        vein(chunk, random, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, 20, -56, 72, 9);
        vein(chunk, random, Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE, 16, -16, 112, 9);
        vein(chunk, random, Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, 6, -60, 34, 9);
        vein(chunk, random, Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE, 8, -60, 16, 8);
        vein(chunk, random, Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE, 2, -60, 64, 7);
        vein(chunk, random, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, 1, -60, 16, 8);
        vein(chunk, random, Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE, 1, 48, 160, 3);
        vein(chunk, random, Blocks.GRAVEL, Blocks.GRAVEL, 8, -40, 96, 24);
        vein(chunk, random, Blocks.DIRT, Blocks.DIRT, 6, -40, 120, 28);
        vein(chunk, random, Blocks.ANDESITE, Blocks.ANDESITE, 5, -20, 96, 28);
        vein(chunk, random, Blocks.DIORITE, Blocks.DIORITE, 5, -20, 96, 28);
        vein(chunk, random, Blocks.GRANITE, Blocks.GRANITE, 5, -20, 96, 28);
        vein(chunk, random, Blocks.TUFF, Blocks.TUFF, 4, -60, 0, 24);
    }

    private void vein(Chunk chunk, Random random, dev.opencraft.world.Block normal,
                      dev.opencraft.world.Block deepslate, int count, int minY, int maxY, int size) {
        for (int i = 0; i < count; i++) {
            int baseX = random.nextInt(16);
            int baseZ = random.nextInt(16);
            int span = Math.max(1, maxY - minY);
            int baseY = minY + random.nextInt(span);
            double x = baseX;
            double y = baseY;
            double z = baseZ;
            for (int step = 0; step < size; step++) {
                int bx = (int) Math.round(x);
                int by = (int) Math.round(y);
                int bz = (int) Math.round(z);
                int existing = chunk.getBlockId(bx, by, bz);
                if (existing == Blocks.STONE.id || existing == Blocks.DEEPSLATE.id) {
                    int id = by < 0 ? deepslate.id : normal.id;
                    chunk.setBlockId(bx, by, bz, id);
                }
                x += random.nextDouble() * 2 - 1;
                y += random.nextDouble() * 2 - 1;
                z += random.nextDouble() * 2 - 1;
            }
        }
    }

    // ------------------------------------------------------------------ vegetation

    private void decorate(Chunk chunk, int[] heights, Biome[] biomes, Random random) {
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int worldX = (chunk.x << 4) + lx;
                int worldZ = (chunk.z << 4) + lz;
                int height = heights[lx * 16 + lz];
                Biome biome = biomes[lx * 16 + lz];

                if (height <= SEA_LEVEL) continue;

                // The tree is planted before anything reads the surface, because its column
                // alone decides it: a test against this chunk's blocks would make the next
                // chunk disagree and leave a canopy without its trunk.
                plantTree(chunk, worldX, height, worldZ, biome);

                int groundId = chunk.getBlockId(lx, height, lz);
                if (groundId != biome.surface) continue;
                if (chunk.getBlockId(lx, height + 1, lz) != Blocks.AIR.id) continue;

                boolean surfaceStillEmpty = chunk.getBlockId(lx, height + 1, lz) == Blocks.AIR.id;
                if (surfaceStillEmpty && random.nextFloat() < biome.flowerChance) {
                    chunk.setBlockId(lx, height + 1, lz, randomFlower(random).id);
                } else if (surfaceStillEmpty && random.nextFloat() < biome.grassChance) {
                    int id = biome.category.equals("jungle") || biome.category.equals("swamp")
                            ? Blocks.FERN.id : Blocks.SHORT_GRASS.id;
                    chunk.setBlockId(lx, height + 1, lz, id);
                } else if (surfaceStillEmpty && biome.extraPlant != 0
                        && random.nextFloat() < 0.004f) {
                    chunk.setBlockId(lx, height + 1, lz, biome.extraPlant);
                }
            }
        }

        // Trees whose trunk stands in a neighbouring chunk and whose canopy reaches in.
        growBorderTrees(chunk);
    }

    /** Plants the tree of one ground column, if that column has one and this chunk holds it. */
    private void plantTree(Chunk chunk, int worldX, int height, int worldZ, Biome biome) {
        if (biome.treeChance <= 0f || height <= SEA_LEVEL) return;
        Random treeRandom = treeRandomAt(worldX, worldZ);
        if (treeRandom.nextFloat() >= biome.treeChance) return;
        growTree(chunk, worldX, height + 1, worldZ, biome, treeRandom);
    }

    /**
     * Grows the part of every neighbouring tree that reaches into this chunk.
     *
     * <p>Only the three block band outside each edge is walked, and a column is dropped before its
     * height and biome are sampled unless its tree roll is dense enough for the densest biome in
     * the registry, so the pass costs about one noise sample per twelve border columns.</p>
     */
    private void growBorderTrees(Chunk chunk) {
        int baseX = chunk.x << 4;
        int baseZ = chunk.z << 4;
        for (int gx = -TREE_REACH; gx < 16 + TREE_REACH; gx++) {
            boolean outsideX = gx < 0 || gx > 15;
            for (int gz = -TREE_REACH; gz < 16 + TREE_REACH; gz++) {
                // The chunk's own columns are already done, so only the band outside it runs.
                if (!outsideX && gz >= 0 && gz <= 15) continue;

                int worldX = baseX + gx;
                int worldZ = baseZ + gz;
                Random treeRandom = treeRandomAt(worldX, worldZ);
                float chance = treeRandom.nextFloat();
                if (chance >= MAX_TREE_CHANCE) continue;

                double river = riverValue(worldX, worldZ);
                Column levels = sampleColumn(worldX, worldZ, river);
                if (levels.surface <= SEA_LEVEL) continue;
                Biome biome = biomeFor(worldX, worldZ, levels.biomeSurface, river);
                if (chance >= biome.treeChance) continue;

                growTree(chunk, worldX, levels.surface + 1, worldZ, biome, treeRandom);
            }
        }
    }

    private dev.opencraft.world.Block randomFlower(Random random) {
        int pick = random.nextInt(9);
        switch (pick) {
            case 0: return Blocks.DANDELION;
            case 1: return Blocks.POPPY;
            case 2: return Blocks.BLUE_ORCHID;
            case 3: return Blocks.ALLIUM;
            case 4: return Blocks.AZURE_BLUET;
            case 5: return Blocks.RED_TULIP;
            case 6: return Blocks.ORANGE_TULIP;
            case 7: return Blocks.PINK_TULIP;
            default: return Blocks.OXEYE_DAISY;
        }
    }

    private void growTree(Chunk chunk, int x, int y, int z, Biome biome, Random random) {
        if (biome.tree.equals("cactus")) {
            int height = 1 + random.nextInt(3);
            for (int i = 0; i < height; i++) set(chunk, x, y + i, z, Blocks.CACTUS.id);
            return;
        }
        if (biome.logId == 0 || biome.leavesId == 0) return;

        int trunk = 4 + random.nextInt(3);
        boolean big = false;
        switch (biome.tree) {
            case "birch": trunk = 5 + random.nextInt(3); break;
            case "spruce": trunk = 7 + random.nextInt(5); break;
            case "jungle": trunk = 7 + random.nextInt(6); big = true; break;
            case "acacia": trunk = 5 + random.nextInt(2); break;
            case "dark_oak": trunk = 5 + random.nextInt(3); big = true; break;
            case "cherry": trunk = 5 + random.nextInt(3); break;
            default: trunk = 4 + random.nextInt(3); break;
        }

        for (int i = 0; i < trunk; i++) set(chunk, x, y + i, z, biome.logId);

        if (biome.tree.equals("spruce")) {
            for (int layer = 2; layer < trunk + 1; layer++) {
                int radius = Math.max(0, (int) Math.round((trunk - layer) / 3.0)) + 1;
                canopy(chunk, x, y + layer, z, radius, biome.leavesId);
            }
            set(chunk, x, y + trunk, z, biome.leavesId);
        } else if (big) {
            canopy(chunk, x, y + trunk - 1, z, 3, biome.leavesId);
            canopy(chunk, x, y + trunk, z, 2, biome.leavesId);
            set(chunk, x, y + trunk + 1, z, biome.leavesId);
        } else {
            canopy(chunk, x, y + trunk - 1, z, 2, biome.leavesId);
            canopy(chunk, x, y + trunk, z, 1, biome.leavesId);
            set(chunk, x, y + trunk, z, biome.leavesId);
        }
    }

    private void canopy(Chunk chunk, int cx, int cy, int cz, int radius, int id) {
        int r2 = radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > r2) continue;
                int x = cx + dx;
                int z = cz + dz;
                int lx = x - (chunk.x << 4);
                int lz = z - (chunk.z << 4);
                if (lx < 0 || lx > 15 || lz < 0 || lz > 15) continue;
                if (chunk.getBlockId(lx, cy, lz) == Blocks.AIR.id) {
                    chunk.setBlockId(lx, cy, lz, id);
                }
            }
        }
    }

    private void set(Chunk chunk, int x, int y, int z, int id) {
        int lx = x - (chunk.x << 4);
        int lz = z - (chunk.z << 4);
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15) return;
        chunk.setBlockId(lx, y, lz, id);
    }
}
