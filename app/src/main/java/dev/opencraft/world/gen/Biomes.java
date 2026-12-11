package dev.opencraft.world.gen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.opencraft.world.Blocks;

/**
 * The biome registry and the climate table that maps temperature, humidity and elevation to
 * a biome. Every overworld biome of the reference version is declared here with its own
 * climate, surface materials, vegetation identity, tints and precipitation.
 */
public final class Biomes {

    private static final List<Biome> ALL = new ArrayList<>();
    private static final Map<String, Biome> BY_KEY = new HashMap<>();

    // ------------------------------------------------------------------ oceans and shores

    public static final Biome OCEAN = biome("ocean", "Ocean", "ocean", 0.5f, 0.5f)
            .ground(Blocks.GRAVEL.id, Blocks.GRAVEL.id, Blocks.GRAVEL.id).cover(0f, 0f, 0).tints(0x8EB971, 0x71A74D, 0x3F76E4);
    public static final Biome DEEP_OCEAN = biome("deep_ocean", "Deep Ocean", "ocean", 0.5f, 0.5f)
            .ground(Blocks.GRAVEL.id, Blocks.GRAVEL.id, Blocks.GRAVEL.id).cover(0f, 0f, 0).tints(0x8EB971, 0x71A74D, 0x3F76E4);
    public static final Biome WARM_OCEAN = biome("warm_ocean", "Warm Ocean", "ocean", 0.8f, 0.6f)
            .ground(Blocks.SAND.id, Blocks.SAND.id, Blocks.SAND.id).cover(0f, 0f, 0).tints(0x8EB971, 0x71A74D, 0x43D5EE);
    public static final Biome LUKEWARM_OCEAN = biome("lukewarm_ocean", "Lukewarm Ocean", "ocean", 0.6f, 0.5f)
            .ground(Blocks.SAND.id, Blocks.SAND.id, Blocks.SAND.id).cover(0f, 0f, 0).tints(0x8EB971, 0x71A74D, 0x45ADF2);
    public static final Biome COLD_OCEAN = biome("cold_ocean", "Cold Ocean", "ocean", 0.2f, 0.5f)
            .ground(Blocks.GRAVEL.id, Blocks.GRAVEL.id, Blocks.GRAVEL.id).cover(0f, 0f, 0).tints(0x8EB971, 0x71A74D, 0x3D57D6);
    public static final Biome FROZEN_OCEAN = biome("frozen_ocean", "Frozen Ocean", "ocean", -0.7f, 0.5f)
            .ground(Blocks.GRAVEL.id, Blocks.GRAVEL.id, Blocks.GRAVEL.id).snow().cover(0f, 0f, 0).tints(0x80B497, 0x60A17B, 0x3938C9);
    // The three deep ocean variants, measured against the reference client's biome registry:
    // they are separate biomes there, not a depth flag on the shallow ones.
    public static final Biome DEEP_COLD_OCEAN = biome("deep_cold_ocean", "Deep Cold Ocean", "ocean", 0.2f, 0.5f)
            .ground(Blocks.GRAVEL.id, Blocks.GRAVEL.id, Blocks.GRAVEL.id).cover(0f, 0f, 0).tints(0x8EB971, 0x71A74D, 0x3D57D6);
    public static final Biome DEEP_FROZEN_OCEAN = biome("deep_frozen_ocean", "Deep Frozen Ocean", "ocean", -0.7f, 0.5f)
            .ground(Blocks.GRAVEL.id, Blocks.GRAVEL.id, Blocks.GRAVEL.id).snow().cover(0f, 0f, 0).tints(0x80B497, 0x60A17B, 0x3938C9);
    public static final Biome DEEP_LUKEWARM_OCEAN = biome("deep_lukewarm_ocean", "Deep Lukewarm Ocean", "ocean", 0.6f, 0.5f)
            .ground(Blocks.SAND.id, Blocks.SAND.id, Blocks.SAND.id).cover(0f, 0f, 0).tints(0x8EB971, 0x71A74D, 0x45ADF2);
    public static final Biome RIVER = biome("river", "River", "river", 0.5f, 0.5f)
            .ground(Blocks.SAND.id, Blocks.SAND.id, Blocks.SAND.id).cover(0f, 0f, 0).tints(0x8EB971, 0x71A74D, 0x3F76E4);
    public static final Biome FROZEN_RIVER = biome("frozen_river", "Frozen River", "river", -0.5f, 0.5f)
            .ground(Blocks.SAND.id, Blocks.SAND.id, Blocks.SAND.id).snow().cover(0f, 0f, 0).tints(0x80B497, 0x60A17B, 0x3938C9);
    public static final Biome BEACH = biome("beach", "Beach", "beach", 0.8f, 0.4f)
            .ground(Blocks.SAND.id, Blocks.SAND.id, Blocks.SAND.id).cover(0f, 0f, 0).tints(0x8EB971, 0x71A74D, 0x3F76E4);
    public static final Biome SNOWY_BEACH = biome("snowy_beach", "Snowy Beach", "beach", 0.05f, 0.3f)
            .ground(Blocks.SAND.id, Blocks.SAND.id, Blocks.SAND.id).snow().cover(0f, 0f, 0).tints(0x83B593, 0x64A278, 0x3D57D6);
    public static final Biome STONY_SHORE = biome("stony_shore", "Stony Shore", "beach", 0.2f, 0.3f)
            .ground(Blocks.STONE.id, Blocks.STONE.id, Blocks.GRAVEL.id).cover(0f, 0f, 0).tints(0x8AB689, 0x6DA36B, 0x3F76E4);
    public static final Biome MUSHROOM_FIELDS = biome("mushroom_fields", "Mushroom Fields", "mushroom", 0.9f, 1f)
            .ground(Blocks.MYCELIUM.id, Blocks.DIRT.id, Blocks.MYCELIUM.id)
            .trees("none", 0, 0, 0f).cover(0.02f, 0f, Blocks.RED_MUSHROOM.id).tints(0x55C93F, 0x2BBB0F, 0x3F76E4);
    public static final Biome CHERRY_GROVE = biome("cherry_grove", "Cherry Grove", "forest", 0.5f, 0.8f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("cherry", Blocks.CHERRY_LOG.id, Blocks.CHERRY_LEAVES.id, 0.02f)
            .cover(0.12f, 0.03f, 0).tints(0xB6DB61, 0xB6DB61, 0x5DB7EF);

    // ------------------------------------------------------------------ temperate

    public static final Biome PLAINS = biome("plains", "Plains", "plains", 0.8f, 0.4f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("oak", Blocks.OAK_LOG.id, Blocks.OAK_LEAVES.id, 0.008f)
            .cover(0.18f, 0.02f, 0).tints(0x91BD59, 0x77AB2F, 0x3F76E4);
    public static final Biome SUNFLOWER_PLAINS = biome("sunflower_plains", "Sunflower Plains", "plains", 0.8f, 0.4f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("oak", Blocks.OAK_LOG.id, Blocks.OAK_LEAVES.id, 0.004f)
            .cover(0.2f, 0.12f, 0).tints(0x91BD59, 0x77AB2F, 0x3F76E4);
    public static final Biome FOREST = biome("forest", "Forest", "forest", 0.7f, 0.8f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("oak", Blocks.OAK_LOG.id, Blocks.OAK_LEAVES.id, 0.06f)
            .cover(0.1f, 0.02f, 0).tints(0x79C05A, 0x59AE30, 0x3F76E4);
    public static final Biome FLOWER_FOREST = biome("flower_forest", "Flower Forest", "forest", 0.7f, 0.8f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("oak", Blocks.OAK_LOG.id, Blocks.OAK_LEAVES.id, 0.035f)
            .cover(0.12f, 0.25f, 0).tints(0x79C05A, 0x59AE30, 0x3F76E4);
    public static final Biome BIRCH_FOREST = biome("birch_forest", "Birch Forest", "forest", 0.6f, 0.6f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("birch", Blocks.BIRCH_LOG.id, Blocks.BIRCH_LEAVES.id, 0.055f)
            .cover(0.08f, 0.02f, 0).tints(0x88BB67, 0x6BA941, 0x3F76E4);
    public static final Biome OLD_GROWTH_BIRCH_FOREST = biome("old_growth_birch_forest", "Old Growth Birch Forest", "forest", 0.6f, 0.6f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("birch", Blocks.BIRCH_LOG.id, Blocks.BIRCH_LEAVES.id, 0.07f)
            .cover(0.08f, 0.02f, 0).tints(0x88BB67, 0x6BA941, 0x3F76E4);
    public static final Biome DARK_FOREST = biome("dark_forest", "Dark Forest", "forest", 0.7f, 0.8f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("dark_oak", Blocks.DARK_OAK_LOG.id, Blocks.DARK_OAK_LEAVES.id, 0.075f)
            .cover(0.06f, 0.01f, Blocks.BROWN_MUSHROOM.id).tints(0x507A32, 0x3F6B23, 0x3F76E4);
    public static final Biome SWAMP = biome("swamp", "Swamp", "swamp", 0.8f, 0.9f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.MUD.id)
            .trees("oak", Blocks.OAK_LOG.id, Blocks.OAK_LEAVES.id, 0.012f)
            .cover(0.1f, 0.005f, Blocks.BROWN_MUSHROOM.id).tints(0x6A7039, 0x6A7039, 0x617B64);
    public static final Biome MANGROVE_SWAMP = biome("mangrove_swamp", "Mangrove Swamp", "swamp", 0.8f, 0.9f)
            .ground(Blocks.MUD.id, Blocks.MUD.id, Blocks.MUD.id)
            .trees("oak", Blocks.MANGROVE_LOG.id, Blocks.MANGROVE_LEAVES.id, 0.035f)
            .cover(0.1f, 0.005f, 0).tints(0x6A7039, 0x8DB127, 0x3A7A6A);
    public static final Biome MEADOW = biome("meadow", "Meadow", "mountain", 0.5f, 0.8f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("oak", Blocks.OAK_LOG.id, Blocks.OAK_LEAVES.id, 0.001f)
            .cover(0.3f, 0.1f, 0).tints(0x83BB6D, 0x63A948, 0x0E4ECF);
    public static final Biome GROVE = biome("grove", "Grove", "mountain", -0.2f, 0.8f)
            .ground(Blocks.SNOW_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("spruce", Blocks.SPRUCE_LOG.id, Blocks.SPRUCE_LEAVES.id, 0.02f)
            .cover(0.05f, 0f, 0).tints(0x80B497, 0x60A17B, 0x3D57D6);

    // ------------------------------------------------------------------ cold

    public static final Biome TAIGA = biome("taiga", "Taiga", "taiga", 0.25f, 0.8f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("spruce", Blocks.SPRUCE_LOG.id, Blocks.SPRUCE_LEAVES.id, 0.06f)
            .cover(0.1f, 0f, 0).tints(0x86B783, 0x68A464, 0x3F76E4);
    public static final Biome OLD_GROWTH_PINE_TAIGA = biome("old_growth_pine_taiga", "Old Growth Pine Taiga", "taiga", 0.3f, 0.8f)
            .ground(Blocks.PODZOL.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("spruce", Blocks.SPRUCE_LOG.id, Blocks.SPRUCE_LEAVES.id, 0.07f)
            .cover(0.12f, 0f, Blocks.BROWN_MUSHROOM.id).tints(0x86B87F, 0x68A55F, 0x3F76E4);
    public static final Biome OLD_GROWTH_SPRUCE_TAIGA = biome("old_growth_spruce_taiga", "Old Growth Spruce Taiga", "taiga", 0.25f, 0.8f)
            .ground(Blocks.PODZOL.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("spruce", Blocks.SPRUCE_LOG.id, Blocks.SPRUCE_LEAVES.id, 0.08f)
            .cover(0.1f, 0f, 0).tints(0x86B87F, 0x68A55F, 0x3F76E4);
    public static final Biome SNOWY_TAIGA = biome("snowy_taiga", "Snowy Taiga", "taiga", -0.5f, 0.4f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("spruce", Blocks.SPRUCE_LOG.id, Blocks.SPRUCE_LEAVES.id, 0.05f)
            .snow().cover(0.04f, 0f, 0).tints(0x80B497, 0x60A17B, 0x3D57D6);
    public static final Biome SNOWY_PLAINS = biome("snowy_plains", "Snowy Plains", "plains", -0.5f, 0.5f)
            .ground(Blocks.SNOW_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("spruce", Blocks.SPRUCE_LOG.id, Blocks.SPRUCE_LEAVES.id, 0.002f)
            .snow().cover(0.01f, 0f, 0).tints(0x80B497, 0x60A17B, 0x3D57D6);
    public static final Biome ICE_SPIKES = biome("ice_spikes", "Ice Spikes", "icy", -0.7f, 0.5f)
            .ground(Blocks.SNOW_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .snow().cover(0f, 0f, 0).tints(0x80B497, 0x60A17B, 0x3D57D6);
    public static final Biome SNOWY_SLOPES = biome("snowy_slopes", "Snowy Slopes", "mountain", -0.3f, 0.9f)
            .ground(Blocks.SNOW_BLOCK.id, Blocks.STONE.id, Blocks.STONE.id)
            .snow().cover(0.01f, 0f, 0).tints(0x80B497, 0x60A17B, 0x3D57D6);
    public static final Biome FROZEN_PEAKS = biome("frozen_peaks", "Frozen Peaks", "mountain", -0.7f, 0.9f)
            .ground(Blocks.SNOW_BLOCK.id, Blocks.PACKED_ICE.id, Blocks.STONE.id)
            .snow().cover(0f, 0f, 0).tints(0x80B497, 0x60A17B, 0x3D57D6);

    // ------------------------------------------------------------------ hot and dry

    public static final Biome DESERT = biome("desert", "Desert", "desert", 2f, 0f)
            .ground(Blocks.SAND.id, Blocks.SAND.id, Blocks.SAND.id)
            .trees("cactus", Blocks.CACTUS.id, 0, 0.004f)
            .cover(0f, 0f, Blocks.DEAD_BUSH.id).tints(0xBFB755, 0xAEA42A, 0x32A598);
    public static final Biome SAVANNA = biome("savanna", "Savanna", "savanna", 1.2f, 0f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("acacia", Blocks.ACACIA_LOG.id, Blocks.ACACIA_LEAVES.id, 0.008f)
            .cover(0.2f, 0f, 0).tints(0xBFB755, 0xAEA42A, 0x3F76E4);
    public static final Biome SAVANNA_PLATEAU = biome("savanna_plateau", "Savanna Plateau", "savanna", 1f, 0f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("acacia", Blocks.ACACIA_LOG.id, Blocks.ACACIA_LEAVES.id, 0.006f)
            .cover(0.2f, 0f, 0).tints(0xBFB755, 0xAEA42A, 0x3F76E4);
    public static final Biome WINDSWEPT_SAVANNA = biome("windswept_savanna", "Windswept Savanna", "savanna", 1.1f, 0f)
            .ground(Blocks.COARSE_DIRT.id, Blocks.STONE.id, Blocks.STONE.id)
            .trees("acacia", Blocks.ACACIA_LOG.id, Blocks.ACACIA_LEAVES.id, 0.004f)
            .cover(0.08f, 0f, 0).tints(0xBFB755, 0xAEA42A, 0x3F76E4);
    public static final Biome BADLANDS = biome("badlands", "Badlands", "mesa", 2f, 0f)
            .ground(Blocks.RED_SAND.id, Blocks.TERRACOTTA_PLAIN.id, Blocks.RED_SAND.id)
            .trees("cactus", Blocks.CACTUS.id, 0, 0.002f)
            .cover(0f, 0f, Blocks.DEAD_BUSH.id).tints(0x90814D, 0x9E814D, 0x4E7F81);
    public static final Biome ERODED_BADLANDS = biome("eroded_badlands", "Eroded Badlands", "mesa", 2f, 0f)
            .ground(Blocks.RED_SAND.id, Blocks.TERRACOTTA_PLAIN.id, Blocks.RED_SAND.id)
            .cover(0f, 0f, Blocks.DEAD_BUSH.id).tints(0x90814D, 0x9E814D, 0x4E7F81);
    public static final Biome WOODED_BADLANDS = biome("wooded_badlands", "Wooded Badlands", "mesa", 2f, 0f)
            .ground(Blocks.RED_SAND.id, Blocks.TERRACOTTA_PLAIN.id, Blocks.RED_SAND.id)
            .trees("oak", Blocks.OAK_LOG.id, Blocks.OAK_LEAVES.id, 0.006f)
            .cover(0.02f, 0f, Blocks.DEAD_BUSH.id).tints(0x90814D, 0x9E814D, 0x4E7F81);

    // ------------------------------------------------------------------ jungle

    public static final Biome JUNGLE = biome("jungle", "Jungle", "jungle", 0.95f, 0.9f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("jungle", Blocks.JUNGLE_LOG.id, Blocks.JUNGLE_LEAVES.id, 0.09f)
            .cover(0.3f, 0.02f, Blocks.BAMBOO.id).tints(0x59C93C, 0x30BB0B, 0x3F76E4);
    public static final Biome SPARSE_JUNGLE = biome("sparse_jungle", "Sparse Jungle", "jungle", 0.95f, 0.8f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("jungle", Blocks.JUNGLE_LOG.id, Blocks.JUNGLE_LEAVES.id, 0.02f)
            .cover(0.25f, 0.02f, 0).tints(0x64C73F, 0x3BBB16, 0x3F76E4);
    public static final Biome BAMBOO_JUNGLE = biome("bamboo_jungle", "Bamboo Jungle", "jungle", 0.95f, 0.9f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("jungle", Blocks.JUNGLE_LOG.id, Blocks.JUNGLE_LEAVES.id, 0.03f)
            .cover(0.35f, 0.01f, Blocks.BAMBOO.id).tints(0x59C93C, 0x30BB0B, 0x3F76E4);

    // ------------------------------------------------------------------ highlands

    public static final Biome WINDSWEPT_HILLS = biome("windswept_hills", "Windswept Hills", "extreme_hills", 0.2f, 0.3f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.STONE.id)
            .trees("spruce", Blocks.SPRUCE_LOG.id, Blocks.SPRUCE_LEAVES.id, 0.008f)
            .cover(0.05f, 0f, 0).tints(0x8AB689, 0x6DA36B, 0x3F76E4);
    public static final Biome WINDSWEPT_GRAVELLY_HILLS = biome("windswept_gravelly_hills", "Windswept Gravelly Hills", "extreme_hills", 0.2f, 0.3f)
            .ground(Blocks.GRAVEL.id, Blocks.STONE.id, Blocks.GRAVEL.id)
            .trees("spruce", Blocks.SPRUCE_LOG.id, Blocks.SPRUCE_LEAVES.id, 0.004f)
            .cover(0.02f, 0f, 0).tints(0x8AB689, 0x6DA36B, 0x3F76E4);
    public static final Biome WINDSWEPT_FOREST = biome("windswept_forest", "Windswept Forest", "extreme_hills", 0.2f, 0.3f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.STONE.id)
            .trees("spruce", Blocks.SPRUCE_LOG.id, Blocks.SPRUCE_LEAVES.id, 0.03f)
            .cover(0.05f, 0f, 0).tints(0x8AB689, 0x6DA36B, 0x3F76E4);
    public static final Biome STONY_PEAKS = biome("stony_peaks", "Stony Peaks", "mountain", 1f, 0.3f)
            .ground(Blocks.STONE.id, Blocks.STONE.id, Blocks.STONE.id)
            .cover(0f, 0f, 0).tints(0x9ABE8C, 0x82AC70, 0x3F76E4);
    public static final Biome JAGGED_PEAKS = biome("jagged_peaks", "Jagged Peaks", "mountain", -0.7f, 0.9f)
            .ground(Blocks.STONE.id, Blocks.STONE.id, Blocks.STONE.id).snow().cover(0f, 0f, 0)
            .tints(0x80B497, 0x60A17B, 0x3D57D6);

    // ------------------------------------------------------------------ caves

    public static final Biome DRIPSTONE_CAVES = biome("dripstone_caves", "Dripstone Caves", "underground", 0.8f, 0.4f)
            .ground(Blocks.STONE.id, Blocks.STONE.id, Blocks.STONE.id).cover(0f, 0f, 0)
            .tints(0x91BD59, 0x77AB2F, 0x3F76E4);
    public static final Biome LUSH_CAVES = biome("lush_caves", "Lush Caves", "underground", 0.5f, 0.5f)
            .ground(Blocks.MOSS_BLOCK.id, Blocks.CLAY.id, Blocks.MOSS_BLOCK.id).cover(0.2f, 0.02f, 0)
            .tints(0x91BD59, 0x77AB2F, 0x3F76E4);
    public static final Biome DEEP_DARK = biome("deep_dark", "Deep Dark", "underground", 0.8f, 0.4f)
            .ground(Blocks.DEEPSLATE.id, Blocks.DEEPSLATE.id, Blocks.DEEPSLATE.id).cover(0f, 0f, 0)
            .tints(0x91BD59, 0x77AB2F, 0x3F76E4);

    // ------------------------------------------------------------------ 26.x biomes

    public static final Biome PALE_GARDEN = biome("pale_garden", "Pale Garden", "forest", 0.4f, 0.7f)
            .ground(Blocks.PALE_MOSS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("oak", Blocks.PALE_OAK_LOG.id, Blocks.PALE_OAK_LEAVES.id, 0.05f)
            .cover(0.06f, 0.02f, 0)
            .tints(0x8A9478, 0x7A8574, 0x3F76E4);
    public static final Biome DAPPLED_FOREST = biome("dappled_forest", "Dappled Forest", "forest", 0.5f, 0.7f)
            .ground(Blocks.GRASS_BLOCK.id, Blocks.DIRT.id, Blocks.DIRT.id)
            .trees("poplar", Blocks.POPLAR_LOG.id, Blocks.RED_POPLAR_LEAVES.id, 0.05f)
            .cover(0.08f, 0.03f, Blocks.RED_SHRUB.id)
            .tints(0xB6A64A, 0xC08A3A, 0x3F76E4);
    public static final Biome SULFUR_CAVES = biome("sulfur_caves", "Sulfur Caves", "underground", 0.9f, 0.3f)
            .ground(Blocks.SULFUR.id, Blocks.CINNABAR.id, Blocks.SULFUR.id).cover(0.02f, 0f, Blocks.SULFUR_SPIKE.id)
            .tints(0xBFB755, 0xAEA42A, 0x6A5A2A);
    // Climate and water colour measured from the reference's ice_caves biome: temperature 0.0,
    // downfall 0.0, water and fog #14559b, with snow layers and ice crystals as features.
    public static final Biome ICE_CAVES = biome("ice_caves", "Ice Caves", "underground", 0f, 0f)
            .ground(Blocks.PACKED_ICE.id, Blocks.CALCITE.id, Blocks.PACKED_ICE.id).cover(0f, 0f, 0)
            .tints(0x80B497, 0x60A17B, 0x14559B).snow();

    // ------------------------------------------------------------------ nether

    public static final Biome NETHER_WASTES = biome("nether_wastes", "Nether Wastes", "nether", 2f, 0f)
            .ground(Blocks.NETHERRACK.id, Blocks.NETHERRACK.id, Blocks.LAVA.id).cover(0f, 0f, 0)
            .tints(0xBFB755, 0xAEA42A, 0x905957);
    public static final Biome SOUL_SAND_VALLEY = biome("soul_sand_valley", "Soul Sand Valley", "nether", 2f, 0f)
            .ground(Blocks.SOUL_SAND.id, Blocks.SOUL_SOIL.id, Blocks.LAVA.id).cover(0f, 0f, 0)
            .tints(0xBFB755, 0xAEA42A, 0x905957);
    public static final Biome CRIMSON_FOREST = biome("crimson_forest", "Crimson Forest", "nether", 2f, 0f)
            .ground(Blocks.CRIMSON_STEM.id, Blocks.NETHERRACK.id, Blocks.LAVA.id).cover(0f, 0f, 0)
            .tints(0xBFB755, 0xAEA42A, 0x905957);
    public static final Biome WARPED_FOREST = biome("warped_forest", "Warped Forest", "nether", 2f, 0f)
            .ground(Blocks.WARPED_STEM.id, Blocks.NETHERRACK.id, Blocks.LAVA.id).cover(0f, 0f, 0)
            .tints(0xBFB755, 0xAEA42A, 0x905957);
    public static final Biome BASALT_DELTAS = biome("basalt_deltas", "Basalt Deltas", "nether", 2f, 0f)
            .ground(Blocks.BASALT.id, Blocks.BLACKSTONE.id, Blocks.LAVA.id).cover(0f, 0f, 0)
            .tints(0xBFB755, 0xAEA42A, 0x905957);

    // ------------------------------------------------------------------ end

    public static final Biome THE_END = biome("the_end", "The End", "the_end", 0.5f, 0.5f)
            .ground(Blocks.END_STONE.id, Blocks.END_STONE.id, Blocks.END_STONE.id).cover(0f, 0f, 0)
            .tints(0x8EB971, 0x71A74D, 0x62529E);
    public static final Biome END_HIGHLANDS = biome("end_highlands", "End Highlands", "the_end", 0.5f, 0.5f)
            .ground(Blocks.END_STONE.id, Blocks.END_STONE.id, Blocks.END_STONE.id).cover(0f, 0f, 0)
            .tints(0x8EB971, 0x71A74D, 0x62529E);
    public static final Biome END_MIDLANDS = biome("end_midlands", "End Midlands", "the_end", 0.5f, 0.5f)
            .ground(Blocks.END_STONE.id, Blocks.END_STONE.id, Blocks.END_STONE.id).cover(0f, 0f, 0)
            .tints(0x8EB971, 0x71A74D, 0x62529E);
    public static final Biome END_BARRENS = biome("end_barrens", "End Barrens", "the_end", 0.5f, 0.5f)
            .ground(Blocks.END_STONE.id, Blocks.END_STONE.id, Blocks.END_STONE.id).cover(0f, 0f, 0)
            .tints(0x8EB971, 0x71A74D, 0x62529E);
    public static final Biome SMALL_END_ISLANDS = biome("small_end_islands", "Small End Islands", "the_end", 0.5f, 0.5f)
            .ground(Blocks.END_STONE.id, Blocks.END_STONE.id, Blocks.END_STONE.id).cover(0f, 0f, 0)
            .tints(0x8EB971, 0x71A74D, 0x62529E);
    /**
     * The reference's void biome. It is registered because the reference registers it, but no
     * dimension of this game generates void terrain yet, so nothing selects it.
     */
    public static final Biome THE_VOID = biome("the_void", "The Void", "void", 0.5f, 0.5f)
            .ground(Blocks.AIR.id, Blocks.AIR.id, Blocks.AIR.id).cover(0f, 0f, 0)
            .tints(0x8EB971, 0x71A74D, 0x3F76E4);

    private Biomes() {
    }

    private static Biome biome(String key, String name, String category, float temperature, float downfall) {
        Biome biome = new Biome(key, name, category).climate(temperature, downfall);
        ALL.add(biome);
        BY_KEY.put(key, biome);
        return biome;
    }

    /**
     * The climate table: maps a column's temperature, humidity and elevation onto a biome.
     * Elevation wins over climate (peaks and oceans), and rivers override everything.
     */
    public static Biome pick(double temperature, double humidity, int surfaceY, int seaLevel, boolean river) {
        float t = (float) temperature;
        float h = (float) humidity;

        if (river) {
            return t < -0.45 ? FROZEN_RIVER : RIVER;
        }
        if (surfaceY < seaLevel - 24) {
            // Deep water picks a deep biome. The reference has a deep variant for the cold and
            // lukewarm oceans and for the frozen one, so depth and temperature both decide.
            if (t < -0.45) return DEEP_FROZEN_OCEAN;
            if (t > 0.7) return WARM_OCEAN;
            if (t > 0.45) return DEEP_LUKEWARM_OCEAN;
            if (t < -0.1) return DEEP_COLD_OCEAN;
            return DEEP_OCEAN;
        }
        if (surfaceY < seaLevel - 4) {
            if (t < -0.45) return FROZEN_OCEAN;
            if (t > 0.7) return WARM_OCEAN;
            if (t > 0.45) return LUKEWARM_OCEAN;
            if (t < -0.1) return COLD_OCEAN;
            return OCEAN;
        }
        if (surfaceY <= seaLevel + 1) {
            if (t < -0.45) return SNOWY_BEACH;
            if (t > 1.2) return STONY_SHORE;
            return BEACH;
        }
        if (surfaceY > 148) {
            if (t < -0.35) return FROZEN_PEAKS;
            if (t > 0.7) return STONY_PEAKS;
            return JAGGED_PEAKS;
        }
        if (surfaceY > 124) {
            if (t < -0.2) return SNOWY_SLOPES;
            if (t > 0.6) return STONY_PEAKS;
            return MEADOW;
        }
        if (surfaceY > 108) {
            if (t < -0.35) return JAGGED_PEAKS;
            if (t < -0.15) return GROVE;
            if (t > 0.9) return SAVANNA_PLATEAU;
            return WINDSWEPT_HILLS;
        }

        if (t < -0.45) {
            if (h < 0.2) return ICE_SPIKES;
            if (h < 0.45) return SNOWY_PLAINS;
            return SNOWY_TAIGA;
        }
        if (t < -0.15) {
            if (h < -0.2) return WINDSWEPT_GRAVELLY_HILLS;
            if (h < 0.15) return WINDSWEPT_HILLS;
            if (h < 0.5) return TAIGA;
            return OLD_GROWTH_SPRUCE_TAIGA;
        }
        if (t < 0.2) {
            if (h < -0.35) return PLAINS;
            if (h < 0.1) return FOREST;
            if (h < 0.35) return BIRCH_FOREST;
            if (h < 0.55) return DARK_FOREST;
            return PALE_GARDEN;
        }
        if (t < 0.55) {
            if (h < -0.4) return PLAINS;
            if (h < -0.1) return FLOWER_FOREST;
            if (h < 0.2) return FOREST;
            if (h < 0.45) return CHERRY_GROVE;
            if (h < 0.62) return DAPPLED_FOREST;
            return SWAMP;
        }
        if (t < 0.9) {
            if (h < -0.3) return SAVANNA;
            if (h < 0.1) return PLAINS;
            if (h < 0.35) return FOREST;
            return JUNGLE;
        }
        if (t < 1.4) {
            if (h < -0.3) return DESERT;
            if (h < 0.1) return SAVANNA;
            if (h < 0.4) return SPARSE_JUNGLE;
            return JUNGLE;
        }
        if (h < -0.2) return DESERT;
        if (h < 0.2) return BADLANDS;
        if (h < 0.5) return WOODED_BADLANDS;
        return BAMBOO_JUNGLE;
    }

    public static Biome get(int index) {
        return index >= 0 && index < ALL.size() ? ALL.get(index) : PLAINS;
    }

    public static Biome byKey(String key) {
        Biome biome = BY_KEY.get(key);
        return biome == null ? PLAINS : biome;
    }

    public static List<Biome> all() {
        return Collections.unmodifiableList(ALL);
    }

    public static int count() {
        return ALL.size();
    }
}
