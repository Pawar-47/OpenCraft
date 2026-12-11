package dev.opencraft.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.opencraft.render.TextureStyle;

/**
 * The block registry.
 *
 * <p>Every block of the reference version is declared here as data: identity, tool hardness,
 * explosion resistance, light emission, collision/occlusion flags, texture style and base
 * colour. Registration order defines the runtime id, so {@code AIR} is always id 0.
 * {@link #audit()} asserts registry invariants at start up, and
 * {@code docs/INVENTORY.md} tracks coverage category by category.</p>
 */
public final class Blocks {

    private static final List<Block> ALL = new ArrayList<>();
    private static final Map<String, Block> BY_KEY = new HashMap<>();

    /** The sixteen dye colours, in the order the reference version uses for coloured blocks. */
    public static final String[] COLORS = {
            "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
    };

    private static final int[] COLOR_RGB = {
            0xE9ECEC, 0xF07613, 0xBD44B3, 0x3AAFD9, 0xF8C627, 0x70B919, 0xED8DAC, 0x3E4447,
            0x8E8E86, 0x158991, 0x792AAC, 0x35399D, 0x724728, 0x546D1B, 0xA12722, 0x141519
    };

    // ------------------------------------------------------------------ core terrain

    public static final Block AIR = block("air").color(0x000000).style(TextureStyle.SOLID)
            .hardness(0f).resistance(0f).solid(false).opaque(false).replaceable().build();
    public static final Block STONE = stone("stone", 0x7D7D7D, 1.5f, 6f);
    public static final Block GRANITE = stone("granite", 0x9A6B5B, 1.5f, 6f);
    public static final Block DIORITE = stone("diorite", 0xBFBFBF, 1.5f, 6f);
    public static final Block ANDESITE = stone("andesite", 0x8C8C8C, 1.5f, 6f);
    public static final Block TUFF = stone("tuff", 0x6D6E63, 1.5f, 6f);
    public static final Block CALCITE = stone("calcite", 0xDFDFDA, 0.75f, 0.75f);
    public static final Block DRIPSTONE_BLOCK = stone("dripstone_block", 0x8A6A5A, 1.5f, 1f);
    public static final Block DEEPSLATE = stone("deepslate", 0x50505A, 3f, 6f);
    public static final Block BEDROCK = stone("bedrock", 0x565656, -1f, 3600000f);
    public static final Block DIRT = soil("dirt", 0x8A5A3B);
    public static final Block COARSE_DIRT = soil("coarse_dirt", 0x7A4F33);
    public static final Block ROOTED_DIRT = soil("rooted_dirt", 0x8F6540);
    public static final Block GRASS_BLOCK = soil("grass_block", 0x6C9A43);
    public static final Block PODZOL = soil("podzol", 0x5C3D1E);
    public static final Block MYCELIUM = soil("mycelium", 0x6F6265);
    public static final Block MUD = soil("mud", 0x3C3A3A);
    public static final Block CLAY = soil("clay", 0xA0A6B4);
    public static final Block GRAVEL = new Block0("gravel", 0x857F7C, TextureStyle.GRAINY, 0.6f, 0.6f).gravity().build();
    public static final Block SAND = new Block0("sand", 0xDBD3A0, TextureStyle.GRAINY, 0.5f, 0.5f).gravity().build();
    public static final Block RED_SAND = new Block0("red_sand", 0xBE7021, TextureStyle.GRAINY, 0.5f, 0.5f).gravity().build();
    public static final Block SANDSTONE = stone("sandstone", 0xD8CF9C, 0.8f, 0.8f);
    public static final Block RED_SANDSTONE = stone("red_sandstone", 0xBB6C24, 0.8f, 0.8f);
    public static final Block SNOW_BLOCK = new Block0("snow_block", 0xF2FAFA, TextureStyle.GRAINY, 0.2f, 0.2f).build();
    public static final Block ICE = stone("ice", 0x92B8F3, 0.5f, 0.5f);
    public static final Block PACKED_ICE = stone("packed_ice", 0x9DBBF0, 0.5f, 0.5f);
    public static final Block BLUE_ICE = stone("blue_ice", 0x74A3E8, 2.8f, 2.8f);
    public static final Block OBSIDIAN = stone("obsidian", 0x1B1524, 50f, 1200f);
    public static final Block MAGMA_BLOCK = stone("magma_block", 0x8A3B12, 0.5f, 0.5f);
    public static final Block WATER = new Block0("water", 0x2F5BC4, TextureStyle.LIQUID, 100f, 100f)
            .solid(false).opaque(false).cutout().liquid().replaceable().states(16).light(0).build();
    public static final Block LAVA = new Block0("lava", 0xD9501A, TextureStyle.LIQUID, 100f, 100f)
            .solid(false).opaque(false).liquid().replaceable().states(16).light(15).build();
    public static final Block FIRE = new Block0("fire", 0xF8A030, TextureStyle.PLANT, 0f, 0f)
            .solid(false).opaque(false).cutout().light(15).build();

    // ------------------------------------------------------------------ ores and minerals

    public static final Block COAL_ORE = ore("coal_ore", 0x4E4E4E, 3f, 3f);
    public static final Block IRON_ORE = ore("iron_ore", 0xB5A18A, 3f, 3f);
    public static final Block COPPER_ORE = ore("copper_ore", 0x9C7048, 3f, 3f);
    public static final Block GOLD_ORE = ore("gold_ore", 0xC7A92E, 3f, 3f);
    public static final Block REDSTONE_ORE = ore("redstone_ore", 0x8C1B1B, 3f, 3f);
    public static final Block LAPIS_ORE = ore("lapis_ore", 0x2A46A8, 3f, 3f);
    public static final Block DIAMOND_ORE = ore("diamond_ore", 0x4FE5DD, 3f, 3f);
    public static final Block EMERALD_ORE = ore("emerald_ore", 0x27C55A, 3f, 3f);
    public static final Block DEEPSLATE_COAL_ORE = ore("deepslate_coal_ore", 0x3A3A3A, 4.5f, 3f);
    public static final Block DEEPSLATE_IRON_ORE = ore("deepslate_iron_ore", 0x7F7268, 4.5f, 3f);
    public static final Block DEEPSLATE_COPPER_ORE = ore("deepslate_copper_ore", 0x7A5A3C, 4.5f, 3f);
    public static final Block DEEPSLATE_GOLD_ORE = ore("deepslate_gold_ore", 0x8C7A2A, 4.5f, 3f);
    public static final Block DEEPSLATE_REDSTONE_ORE = ore("deepslate_redstone_ore", 0x6A1616, 4.5f, 3f);
    public static final Block DEEPSLATE_LAPIS_ORE = ore("deepslate_lapis_ore", 0x1E3380, 4.5f, 3f);
    public static final Block DEEPSLATE_DIAMOND_ORE = ore("deepslate_diamond_ore", 0x3AB5B0, 4.5f, 3f);
    public static final Block DEEPSLATE_EMERALD_ORE = ore("deepslate_emerald_ore", 0x1E9E48, 4.5f, 3f);
    public static final Block NETHER_QUARTZ_ORE = ore("nether_quartz_ore", 0xA33A2E, 3f, 3f);
    public static final Block NETHER_GOLD_ORE = ore("nether_gold_ore", 0xB03A2E, 3f, 3f);
    public static final Block ANCIENT_DEBRIS = stone("ancient_debris", 0x5B4038, 30f, 1200f);

    public static final Block COAL_BLOCK = mineral("coal_block", 0x141414);
    public static final Block IRON_BLOCK = mineral("iron_block", 0xD8D8D8);
    public static final Block COPPER_BLOCK = mineral("copper_block", 0xC07550);
    public static final Block GOLD_BLOCK = mineral("gold_block", 0xF8D64A);
    public static final Block REDSTONE_BLOCK = mineral("redstone_block", 0xA81C1C);
    public static final Block LAPIS_BLOCK = mineral("lapis_block", 0x1F3A9E);
    public static final Block DIAMOND_BLOCK = mineral("diamond_block", 0x63E7DE);
    public static final Block EMERALD_BLOCK = mineral("emerald_block", 0x2ECC63);
    public static final Block NETHERITE_BLOCK = mineral("netherite_block", 0x4A4245);
    public static final Block AMETHYST_BLOCK = mineral("amethyst_block", 0x8B6BC4);
    public static final Block QUARTZ_BLOCK = mineral("quartz_block", 0xE8E2D6);
    public static final Block RAW_IRON_BLOCK = mineral("raw_iron_block", 0xA38E76);
    public static final Block RAW_COPPER_BLOCK = mineral("raw_copper_block", 0x9A6E4A);
    public static final Block RAW_GOLD_BLOCK = mineral("raw_gold_block", 0xB59A2E);

    // ------------------------------------------------------------------ stone families

    public static final Block COBBLESTONE = stoneBrick("cobblestone", 0x7A7A7A, 2f, 6f);
    public static final Block MOSSY_COBBLESTONE = stoneBrick("mossy_cobblestone", 0x6B7A5E, 2f, 6f);
    public static final Block STONE_BRICKS = stoneBrick("stone_bricks", 0x7B7B7B, 1.5f, 6f);
    public static final Block MOSSY_STONE_BRICKS = stoneBrick("mossy_stone_bricks", 0x6C7A5C, 1.5f, 6f);
    public static final Block CRACKED_STONE_BRICKS = stoneBrick("cracked_stone_bricks", 0x767676, 1.5f, 6f);
    public static final Block CHISELED_STONE_BRICKS = stoneBrick("chiseled_stone_bricks", 0x7E7E7E, 1.5f, 6f);
    public static final Block SMOOTH_STONE = stoneBrick("smooth_stone", 0x9A9A9A, 2f, 6f);
    public static final Block DEEPSLATE_BRICKS = stoneBrick("deepslate_bricks", 0x4A4A51, 3.5f, 6f);
    public static final Block POLISHED_DEEPSLATE = stoneBrick("polished_deepslate", 0x4E4E56, 3.5f, 6f);
    public static final Block BRICKS = stoneBrick("bricks", 0x96605A, 2f, 6f);
    public static final Block PRISMARINE = stoneBrick("prismarine", 0x63A597, 1.5f, 6f);
    public static final Block DARK_PRISMARINE = stoneBrick("dark_prismarine", 0x33594E, 1.5f, 6f);
    public static final Block PRISMARINE_BRICKS = stoneBrick("prismarine_bricks", 0x6FB1A1, 1.5f, 6f);
    public static final Block SEA_LANTERN = new Block0("sea_lantern", 0xC9DED2, TextureStyle.CRAFTED, 0.3f, 0.3f).light(15).build();
    public static final Block GLASS = new Block0("glass", 0xBFD9E0, TextureStyle.GLASS, 0.3f, 0.3f)
            .opaque(false).cutout().build();
    public static final Block TINTED_GLASS = new Block0("tinted_glass", 0x2B2B33, TextureStyle.GLASS, 0.3f, 0.3f)
            .opaque(false).cutout().build();

    // ------------------------------------------------------------------ wood types

    public static final Block OAK_LOG = log("oak_log", 0x9C7F4E);
    public static final Block SPRUCE_LOG = log("spruce_log", 0x6B4F2A);
    public static final Block BIRCH_LOG = log("birch_log", 0xD7CBA7);
    public static final Block JUNGLE_LOG = log("jungle_log", 0x9A6B3F);
    public static final Block ACACIA_LOG = log("acacia_log", 0xA8562A);
    public static final Block DARK_OAK_LOG = log("dark_oak_log", 0x4A3319);
    public static final Block MANGROVE_LOG = log("mangrove_log", 0x6A3B33);
    public static final Block CHERRY_LOG = log("cherry_log", 0xD9A0A6);

    public static final Block OAK_PLANKS = planks("oak_planks", 0xB08B4E);
    public static final Block SPRUCE_PLANKS = planks("spruce_planks", 0x7A5A34);
    public static final Block BIRCH_PLANKS = planks("birch_planks", 0xD7C89B);
    public static final Block JUNGLE_PLANKS = planks("jungle_planks", 0xB08052);
    public static final Block ACACIA_PLANKS = planks("acacia_planks", 0xB4703A);
    public static final Block DARK_OAK_PLANKS = planks("dark_oak_planks", 0x5A4126);
    public static final Block MANGROVE_PLANKS = planks("mangrove_planks", 0x7B4238);
    public static final Block CHERRY_PLANKS = planks("cherry_planks", 0xE0B0B5);

    public static final Block OAK_LEAVES = leaves("oak_leaves", 0x5C8A3A);
    public static final Block SPRUCE_LEAVES = leaves("spruce_leaves", 0x3A5A2E);
    public static final Block BIRCH_LEAVES = leaves("birch_leaves", 0x7AA84E);
    public static final Block JUNGLE_LEAVES = leaves("jungle_leaves", 0x3F8A26);
    public static final Block ACACIA_LEAVES = leaves("acacia_leaves", 0x6E8A2E);
    public static final Block DARK_OAK_LEAVES = leaves("dark_oak_leaves", 0x3A6A2A);
    public static final Block MANGROVE_LEAVES = leaves("mangrove_leaves", 0x4F8A3F);
    public static final Block CHERRY_LEAVES = leaves("cherry_leaves", 0xE8A8C2);

    public static final Block OAK_SAPLING = sapling("oak_sapling", 0x5C8A3A);
    public static final Block SPRUCE_SAPLING = sapling("spruce_sapling", 0x3A5A2E);
    public static final Block BIRCH_SAPLING = sapling("birch_sapling", 0x7AA84E);
    public static final Block JUNGLE_SAPLING = sapling("jungle_sapling", 0x3F8A26);
    public static final Block ACACIA_SAPLING = sapling("acacia_sapling", 0x6E8A2E);
    public static final Block DARK_OAK_SAPLING = sapling("dark_oak_sapling", 0x3A6A2A);

    public static final Block BOOKSHELF = new Block0("bookshelf", 0x6B4A2A, TextureStyle.CRAFTED, 1.5f, 1.5f).build();
    public static final Block CRAFTING_TABLE = new Block0("crafting_table", 0x8A5A34, TextureStyle.CRAFTED, 2.5f, 2.5f).build();
    public static final Block CHEST = new Block0("chest", 0x8A6A32, TextureStyle.CRAFTED, 2.5f, 2.5f).states(4).build();
    public static final Block TRAPPED_CHEST = new Block0("trapped_chest", 0x8A6A32, TextureStyle.CRAFTED, 2.5f, 2.5f).states(4).build();
    public static final Block BARREL = new Block0("barrel", 0x8A6A32, TextureStyle.CRAFTED, 2.5f, 2.5f).states(4).build();
    public static final Block FURNACE = new Block0("furnace", 0x7C7C7C, TextureStyle.STONE_BRICK, 3.5f, 3.5f).states(8).build();
    public static final Block BLAST_FURNACE = new Block0("blast_furnace", 0x6E6E70, TextureStyle.STONE_BRICK, 3.5f, 3.5f).states(8).build();
    public static final Block SMOKER = new Block0("smoker", 0x6E5A48, TextureStyle.STONE_BRICK, 3.5f, 3.5f).states(8).build();
    public static final Block STONECUTTER = new Block0("stonecutter", 0x8A8A8A, TextureStyle.STONE_BRICK, 3.5f, 3.5f).states(4).build();
    public static final Block SMITHING_TABLE = new Block0("smithing_table", 0x5A4A44, TextureStyle.CRAFTED, 2.5f, 2.5f).build();
    public static final Block ANVIL = new Block0("anvil", 0x4A4A4A, TextureStyle.METAL, 5f, 1200f).states(4).build();
    public static final Block LADDER = new Block0("ladder", 0x9C7F4E, TextureStyle.PLANK, 0.4f, 0.4f)
            .solid(false).opaque(false).cutout().states(8).build();
    public static final Block SCAFFOLDING = new Block0("scaffolding", 0xC7A85A, TextureStyle.CRAFTED, 0.4f, 0.4f)
            .solid(false).opaque(false).cutout().states(8).build();

    // ------------------------------------------------------------------ vegetation

    public static final Block SHORT_GRASS = plant("short_grass", 0x6FA843);
    public static final Block FERN = plant("fern", 0x5E9440);
    public static final Block DEAD_BUSH = plant("dead_bush", 0x8A6A34);
    public static final Block DANDELION = flower("dandelion", 0xF4D93E);
    public static final Block POPPY = flower("poppy", 0xD63A2E);
    public static final Block BLUE_ORCHID = flower("blue_orchid", 0x2F9CD9);
    public static final Block ALLIUM = flower("allium", 0xA05AC8);
    public static final Block AZURE_BLUET = flower("azure_bluet", 0xE4E4D8);
    public static final Block RED_TULIP = flower("red_tulip", 0xC23A2E);
    public static final Block ORANGE_TULIP = flower("orange_tulip", 0xE07A2A);
    public static final Block WHITE_TULIP = flower("white_tulip", 0xEDEDE2);
    public static final Block PINK_TULIP = flower("pink_tulip", 0xE29AC0);
    public static final Block OXEYE_DAISY = flower("oxeye_daisy", 0xEDEDDD);
    public static final Block CORNFLOWER = flower("cornflower", 0x4A66C8);
    public static final Block LILY_OF_THE_VALLEY = flower("lily_of_the_valley", 0xE8F0E0);
    public static final Block BROWN_MUSHROOM = plant("brown_mushroom", 0x9A7A62);
    public static final Block RED_MUSHROOM = plant("red_mushroom", 0xC23A2E);
    public static final Block CACTUS = new Block0("cactus", 0x4E8A38, TextureStyle.PLANT, 0.4f, 0.4f)
            .opaque(false).cutout().states(16).build();
    public static final Block SUGAR_CANE = plant("sugar_cane", 0x8AC458);
    public static final Block BAMBOO = plant("bamboo", 0x7AA83A);
    public static final Block PUMPKIN = new Block0("pumpkin", 0xD98A1E, TextureStyle.CRAFTED, 1f, 1f).states(4).build();
    public static final Block MELON = new Block0("melon", 0x6EA83A, TextureStyle.CRAFTED, 1f, 1f).build();
    public static final Block WHEAT_CROP = crop("wheat", 0xC8B84A);
    public static final Block CARROTS_CROP = crop("carrots", 0xE08A2A);
    public static final Block POTATOES_CROP = crop("potatoes", 0x8AA83A);
    public static final Block BEETROOTS_CROP = crop("beetroots", 0xA82E3A);
    public static final Block NETHER_WART = crop("nether_wart", 0x9A1E2E);
    public static final Block SWEET_BERRY_BUSH = crop("sweet_berry_bush", 0x5C8A3A);
    public static final Block LILY_PAD = new Block0("lily_pad", 0x4A8A2E, TextureStyle.PLANT, 0f, 0f)
            .solid(false).opaque(false).cutout().states(4).build();
    public static final Block VINE = new Block0("vine", 0x3A7A2A, TextureStyle.LEAVES, 0.2f, 0.2f)
            .solid(false).opaque(false).cutout().states(16).build();
    public static final Block GLOW_LICHEN = new Block0("glow_lichen", 0x7AA8A0, TextureStyle.LEAVES, 0.2f, 0.2f)
            .solid(false).opaque(false).cutout().light(7).build();
    public static final Block MOSS_BLOCK = new Block0("moss_block", 0x5E8A3A, TextureStyle.GRAINY, 0.1f, 0.1f).build();

    // ------------------------------------------------------------------ nether and end

    public static final Block NETHERRACK = stone("netherrack", 0x6E2020, 0.4f, 0.4f);
    public static final Block SOUL_SAND = soil("soul_sand", 0x51413A);
    public static final Block SOUL_SOIL = soil("soul_soil", 0x4A3A32);
    public static final Block BASALT = stone("basalt", 0x4A4A50, 1.25f, 4.2f);
    public static final Block BLACKSTONE = stone("blackstone", 0x2E2A30, 1.5f, 6f);
    public static final Block GLOWSTONE = new Block0("glowstone", 0xC9A85A, TextureStyle.CRAFTED, 0.3f, 0.3f).light(15).build();
    public static final Block CRIMSON_STEM = log("crimson_stem", 0x6A2E44);
    public static final Block WARPED_STEM = log("warped_stem", 0x2E6A62);
    public static final Block CRIMSON_PLANKS = planks("crimson_planks", 0x6A2E44);
    public static final Block WARPED_PLANKS = planks("warped_planks", 0x2E6A62);
    public static final Block NETHER_WART_BLOCK = new Block0("nether_wart_block", 0x8A1E2A, TextureStyle.GRAINY, 1f, 1f).build();
    public static final Block END_STONE = stone("end_stone", 0xDBDE9E, 3f, 9f);
    public static final Block END_STONE_BRICKS = stoneBrick("end_stone_bricks", 0xD2D596, 3f, 9f);
    public static final Block PURPUR_BLOCK = stoneBrick("purpur_block", 0xA87AA8, 1.5f, 6f);
    public static final Block CHORUS_PLANT = new Block0("chorus_plant", 0x8A5A8A, TextureStyle.GRAINY, 0.4f, 0.4f)
            .opaque(false).cutout().solid(false).build();

    // ------------------------------------------------------------------ redstone and technical

    public static final Block REDSTONE_WIRE = new Block0("redstone_wire", 0xA81C1C, TextureStyle.SOLID, 0f, 0f)
            .solid(false).opaque(false).cutout().states(16).build();
    public static final Block REDSTONE_TORCH = new Block0("redstone_torch", 0xB42A2A, TextureStyle.CRAFTED, 0f, 0f)
            .solid(false).opaque(false).cutout().light(7).states(2).shape(BlockShape.TORCH).build();
    public static final Block TORCH = new Block0("torch", 0xE0C070, TextureStyle.CRAFTED, 0f, 0f)
            .solid(false).opaque(false).cutout().light(14).states(2).shape(BlockShape.TORCH).build();
    public static final Block SOUL_TORCH = new Block0("soul_torch", 0x6EC8D8, TextureStyle.CRAFTED, 0f, 0f)
            .solid(false).opaque(false).cutout().light(10).states(2).shape(BlockShape.TORCH).build();
    public static final Block LANTERN = new Block0("lantern", 0x8A7A5A, TextureStyle.CRAFTED, 3.5f, 3.5f)
            .solid(false).opaque(false).cutout().light(15).states(4).build();
    public static final Block CAMPFIRE = new Block0("campfire", 0x8A5A2A, TextureStyle.CRAFTED, 2f, 2f)
            .solid(false).opaque(false).cutout().light(15).states(8).build();
    public static final Block REPEATER = new Block0("repeater", 0x9A9A94, TextureStyle.CRAFTED, 0f, 0f)
            .solid(false).opaque(false).cutout().states(16).build();
    public static final Block COMPARATOR = new Block0("comparator", 0x9A9A94, TextureStyle.CRAFTED, 0f, 0f)
            .solid(false).opaque(false).cutout().states(16).build();
    public static final Block PISTON = new Block0("piston", 0x9A8A6A, TextureStyle.CRAFTED, 1.5f, 1.5f).states(12).build();
    public static final Block STICKY_PISTON = new Block0("sticky_piston", 0x7A9A4A, TextureStyle.CRAFTED, 1.5f, 1.5f).states(12).build();
    public static final Block OBSERVER = new Block0("observer", 0x6A6A6A, TextureStyle.CRAFTED, 3f, 3f).states(12).build();
    public static final Block DISPENSER = new Block0("dispenser", 0x7A7A74, TextureStyle.CRAFTED, 3.5f, 3.5f).states(12).build();
    public static final Block DROPPER = new Block0("dropper", 0x7A7A74, TextureStyle.CRAFTED, 3.5f, 3.5f).states(12).build();
    public static final Block HOPPER = new Block0("hopper", 0x4A4A4E, TextureStyle.METAL, 3f, 4.8f).states(12).build();
    public static final Block RAIL = new Block0("rail", 0x9A9A8A, TextureStyle.METAL, 0.7f, 0.7f)
            .solid(false).opaque(false).cutout().states(16).build();
    public static final Block POWERED_RAIL = new Block0("powered_rail", 0xC0A050, TextureStyle.METAL, 0.7f, 0.7f)
            .solid(false).opaque(false).cutout().states(16).build();
    public static final Block DETECTOR_RAIL = new Block0("detector_rail", 0x9A8A6A, TextureStyle.METAL, 0.7f, 0.7f)
            .solid(false).opaque(false).cutout().states(16).build();
    public static final Block ACTIVATOR_RAIL = new Block0("activator_rail", 0xB07A4A, TextureStyle.METAL, 0.7f, 0.7f)
            .solid(false).opaque(false).cutout().states(16).build();
    public static final Block LEVER = new Block0("lever", 0x8A7A5A, TextureStyle.CRAFTED, 0.5f, 0.5f)
            .solid(false).opaque(false).cutout().states(16).build();
    public static final Block STONE_BUTTON = button("stone_button", 0x8A8A8A, TextureStyle.CRAFTED);
    public static final Block STONE_PRESSURE_PLATE = pressurePlate("stone_pressure_plate", 0x8A8A8A, TextureStyle.CRAFTED);
    public static final Block LIGHT_WEIGHTED_PRESSURE_PLATE = pressurePlate("light_weighted_pressure_plate", 0xF0D080, TextureStyle.METAL);
    public static final Block HEAVY_WEIGHTED_PRESSURE_PLATE = pressurePlate("heavy_weighted_pressure_plate", 0x8A8A8A, TextureStyle.METAL);
    public static final Block POLISHED_BLACKSTONE_BUTTON = button("polished_blackstone_button", 0x3A3A3E, TextureStyle.STONE_BRICK);
    public static final Block POLISHED_BLACKSTONE_PRESSURE_PLATE = pressurePlate("polished_blackstone_pressure_plate", 0x3A3A3E, TextureStyle.STONE_BRICK);
    public static final Block REDSTONE_LAMP = new Block0("redstone_lamp", 0xA87A3A, TextureStyle.CRAFTED, 0.3f, 0.3f).states(2).build();
    public static final Block TARGET = new Block0("target", 0xE0C8C8, TextureStyle.CRAFTED, 0.5f, 0.5f).states(16).build();
    public static final Block NOTE_BLOCK = new Block0("note_block", 0x7A5A3A, TextureStyle.PLANK, 0.8f, 0.8f).states(16).build();
    public static final Block JUKEBOX = new Block0("jukebox", 0x7A5A3A, TextureStyle.CRAFTED, 2f, 2f).states(2).build();
    public static final Block DAYLIGHT_DETECTOR = new Block0("daylight_detector", 0xB0A080, TextureStyle.CRAFTED, 0.2f, 0.2f).states(16).build();
    public static final Block TRIPWIRE = new Block0("tripwire", 0xA8A8A8, TextureStyle.SOLID, 0f, 0f)
            .solid(false).opaque(false).cutout().states(16).build();
    public static final Block TRIPWIRE_HOOK = new Block0("tripwire_hook", 0x9A9A8A, TextureStyle.METAL, 0f, 0f)
            .solid(false).opaque(false).cutout().states(8).build();
    public static final Block SPAWNER = new Block0("spawner", 0x2A3A44, TextureStyle.GLASS, 5f, 5f).opaque(false).cutout().states(3).build();
    public static final Block BEACON = new Block0("beacon", 0x8AD8D8, TextureStyle.GLASS, 3f, 3f).opaque(false).cutout().build();
    public static final Block ENCHANTING_TABLE = new Block0("enchanting_table", 0x8A2E3A, TextureStyle.CRAFTED, 5f, 1200f).build();
    public static final Block BREWING_STAND = new Block0("brewing_stand", 0xB0A080, TextureStyle.METAL, 0.5f, 0.5f)
            .solid(false).opaque(false).cutout().states(8).build();
    public static final Block CAULDRON = new Block0("cauldron", 0x4A4A4E, TextureStyle.METAL, 2f, 2f).solid(false).opaque(false).cutout().states(16).build();
    public static final Block NETHER_PORTAL = new Block0("nether_portal", 0x8A3AC8, TextureStyle.GLASS, -1f, 0f)
            .solid(false).opaque(false).cutout().light(11).states(2).build();
    public static final Block END_PORTAL_FRAME = new Block0("end_portal_frame", 0x3A6A56, TextureStyle.STONE_BRICK, -1f, 3600000f).states(8).build();
    public static final Block END_PORTAL = new Block0("end_portal", 0x1A0A2A, TextureStyle.GLASS, -1f, 0f)
            .solid(false).opaque(false).cutout().light(15).build();
    public static final Block BUDDING_AMETHYST = new Block0("budding_amethyst", 0x8B6BC4, TextureStyle.GRAINY, 1.5f, 1.5f).states(4).build();

    // ------------------------------------------------------------------ 26.x additions

    public static final Block PALE_OAK_LOG = log("pale_oak_log", 0x6E6A5A);
    public static final Block PALE_OAK_WOOD = log("pale_oak_wood", 0x625E50);
    public static final Block PALE_OAK_PLANKS = planks("pale_oak_planks", 0xA89E8C);
    public static final Block PALE_OAK_LEAVES = leaves("pale_oak_leaves", 0x7A8574);
    public static final Block PALE_OAK_SAPLING = sapling("pale_oak_sapling", 0x7A8574);
    public static final Block PALE_MOSS_BLOCK = new Block0("pale_moss_block", 0x7E8A6E, TextureStyle.GRAINY, 0.1f, 0.1f).build();
    public static final Block PALE_HANGING_MOSS = plant("pale_hanging_moss", 0x8A9478);
    public static final Block OPEN_EYEBLOSSOM = flower("open_eyeblossom", 0xE8E4D8);
    public static final Block CLOSED_EYEBLOSSOM = flower("closed_eyeblossom", 0x8A7A6A);
    public static final Block CREAKING_HEART = new Block0("creaking_heart", 0x5A4A3A, TextureStyle.LOG_SIDE, 3f, 3f).build();

    public static final Block POPLAR_LOG = log("poplar_log", 0xC8B48A);
    public static final Block POPLAR_WOOD = log("poplar_wood", 0xBCA87E);
    public static final Block POPLAR_PLANKS = planks("poplar_planks", 0xD8C49A);
    public static final Block BAMBOO_PLANKS = planks("bamboo_planks", 0xC6B25A);
    public static final Block BAMBOO_MOSAIC = planks("bamboo_mosaic", 0xCBB86A);
    public static final Block RED_POPLAR_LEAVES = leaves("red_poplar_leaves", 0xB8543A);
    public static final Block ORANGE_POPLAR_LEAVES = leaves("orange_poplar_leaves", 0xD8862A);
    public static final Block YELLOW_POPLAR_LEAVES = leaves("yellow_poplar_leaves", 0xD8C43A);
    public static final Block POPLAR_SAPLING = sapling("poplar_sapling", 0xD8C49A);
    public static final Block RED_SHRUB = plant("red_shrub", 0xA8422A);

    public static final Block SULFUR = stone("sulfur", 0xC8B44A, 1.5f, 6f);
    public static final Block POTENT_SULFUR = new Block0("potent_sulfur", 0xD8C45A, TextureStyle.ORE, 1.5f, 6f).light(7).build();
    public static final Block SULFUR_SPIKE = plant("sulfur_spike", 0xC8B44A);
    public static final Block POLISHED_SULFUR = stoneBrick("polished_sulfur", 0xD2BE52, 1.5f, 6f);
    public static final Block SULFUR_BRICKS = stoneBrick("sulfur_bricks", 0xBFAE46, 1.5f, 6f);
    public static final Block CHISELED_SULFUR = stoneBrick("chiseled_sulfur", 0xC8B44A, 1.5f, 6f);
    public static final Block CINNABAR = stone("cinnabar", 0xA8323A, 1.5f, 6f);
    public static final Block POLISHED_CINNABAR = stoneBrick("polished_cinnabar", 0xB03C42, 1.5f, 6f);
    public static final Block CINNABAR_BRICKS = stoneBrick("cinnabar_bricks", 0x9A2E34, 1.5f, 6f);
    public static final Block CHISELED_CINNABAR = stoneBrick("chiseled_cinnabar", 0xA8323A, 1.5f, 6f);
    public static final Block CHISELED_SOULSHALE = stoneBrick("chiseled_soulshale", 0x3A4A4A, 1.5f, 6f);

    public static final Block BRITTLE_ICE = new Block0("brittle_ice", 0x9AC8F0, TextureStyle.GLASS, 0.5f, 0.5f)
            .opaque(false).cutout().build();
    public static final Block ICE_CRYSTAL = new Block0("ice_crystal", 0xB8E0F8, TextureStyle.CRAFTED, 0.6f, 0.6f)
            .light(4).build();
    public static final Block ICICLE = plant("icicle", 0xC8E8F8);
    public static final Block PACKED_ICE_BRICKS = stoneBrick("packed_ice_bricks", 0x9DBBF0, 1.5f, 6f);
    public static final Block CHISELED_PACKED_ICE = stoneBrick("chiseled_packed_ice", 0xA8C4F2, 1.5f, 6f);
    public static final Block SNOW_BRICKS = stoneBrick("snow_bricks", 0xE4EEF2, 0.6f, 0.6f);
    public static final Block POLISHED_CALCITE = stoneBrick("polished_calcite", 0xE2E2DC, 0.9f, 0.9f);
    public static final Block POLISHED_CALCITE_BRICKS = stoneBrick("polished_calcite_bricks", 0xDCDCD6, 0.9f, 0.9f);
    public static final Block CALCITE_PILLAR = stoneBrick("calcite_pillar", 0xE6E6E0, 0.9f, 0.9f);

    public static final Block COPPER_GRATE = new Block0("copper_grate", 0xC07550, TextureStyle.METAL, 3f, 6f)
            .opaque(false).cutout().build();
    public static final Block COPPER_BULB = new Block0("copper_bulb", 0xC07A56, TextureStyle.METAL, 3f, 6f).light(15).states(8).build();
    public static final Block COPPER_CHEST = new Block0("copper_chest", 0xC07550, TextureStyle.METAL, 3f, 6f).states(4).build();
    public static final Block COPPER_GOLEM_STATUE = new Block0("copper_golem_statue", 0xC07550, TextureStyle.METAL, 3f, 6f).states(4).build();
    public static final Block CUT_COPPER = stoneBrick("cut_copper", 0xC07550, 3f, 6f);
    public static final Block CHISELED_COPPER = stoneBrick("chiseled_copper", 0xBC7048, 3f, 6f);
    public static final Block LIGHTNING_ROD = new Block0("lightning_rod", 0xC07550, TextureStyle.METAL, 3f, 6f)
            .solid(false).opaque(false).cutout().states(6).build();

    static {
        String[] oxidation = {"", "exposed_", "weathered_", "oxidized_"};
        int[] oxidationColor = {0xC07550, 0xA97A5E, 0x8A9A7A, 0x4F8A72};
        // The unoxidised members are declared above, so the loop only adds the weathered states.
        for (int i = 1; i < oxidation.length; i++) {
            String prefix = oxidation[i];
            int color = oxidationColor[i];
            new Block0(prefix + "copper_grate", color, TextureStyle.METAL, 3f, 6f)
                    .opaque(false).cutout().build();
            new Block0(prefix + "copper_bulb", color, TextureStyle.METAL, 3f, 6f).light(15).states(8).build();
            new Block0(prefix + "copper_chest", color, TextureStyle.METAL, 3f, 6f).states(4).build();
            new Block0(prefix + "copper_golem_statue", color, TextureStyle.METAL, 3f, 6f).states(4).build();
            stoneBrick(prefix + "cut_copper", color, 3f, 6f);
            stoneBrick(prefix + "chiseled_copper", color, 3f, 6f);
            new Block0(prefix + "lightning_rod", color, TextureStyle.METAL, 3f, 6f)
                    .solid(false).opaque(false).cutout().states(6).build();
        }
    }

    // ------------------------------------------------------------------ coloured sets

    public static final Block[] WOOL = new Block[16];
    public static final Block[] CONCRETE = new Block[16];
    public static final Block[] CONCRETE_POWDER = new Block[16];
    public static final Block[] TERRACOTTA = new Block[16];
    public static final Block[] STAINED_GLASS = new Block[16];
    public static final Block[] BED = new Block[16];
    public static final Block[] BANNER = new Block[16];
    public static final Block[] WALL_BANNER = new Block[16];
    public static final Block[] CANDLE = new Block[16];
    public static final Block[] CANDLE_CAKE = new Block[16];
    public static final Block PLAIN_CANDLE = candleBlock("candle", 0xF0E8DC);
    public static final Block PLAIN_CANDLE_CAKE = cakeCandleBlock("candle_cake", 0xF0E8DC);
    /** A cake, eaten a slice at a time; its meta is the bite count, measured from its models. */
    public static final Block CAKE = block("cake").color(0xE8D6B0).style(TextureStyle.GRAINY)
            .hardness(0.5f).resistance(0.5f).opaque(false).cutout().states(7)
            .shape(BlockShape.CAKE).build();
    public static final Block TERRACOTTA_PLAIN = stone("terracotta", 0x8A5A3C, 1.25f, 4.2f);

    static {
        for (int i = 0; i < 16; i++) {
            int rgb = COLOR_RGB[i];
            String color = COLORS[i];
            WOOL[i] = new Block0(color + "_wool", rgb, TextureStyle.WOOL, 0.8f, 0.8f).build();
            CONCRETE[i] = new Block0(color + "_concrete", rgb, TextureStyle.SOLID, 1.8f, 1.8f).build();
            CONCRETE_POWDER[i] = new Block0(color + "_concrete_powder", rgb, TextureStyle.GRAINY, 0.5f, 0.5f).gravity().build();
            TERRACOTTA[i] = new Block0(color + "_terracotta", rgb, TextureStyle.GRAINY, 1.25f, 4.2f).build();
            STAINED_GLASS[i] = new Block0(color + "_stained_glass", rgb, TextureStyle.GLASS, 0.3f, 0.3f)
                    .opaque(false).cutout().build();
            BED[i] = bed(color + "_bed", rgb);
            BANNER[i] = banner(color + "_banner", rgb, BlockShape.BANNER);
            WALL_BANNER[i] = banner(color + "_wall_banner", rgb, BlockShape.WALL_BANNER);
            CANDLE[i] = candleBlock(color + "_candle", rgb);
            CANDLE_CAKE[i] = cakeCandleBlock(color + "_candle_cake", rgb);
        }
    }

    static {
        // Stairs and slabs for every masonry material that has them, then for every wood type
        // and every coloured set. Geometry lives in the mesher, so these are real shapes.
        String[] masonry = {
                "stone", "cobblestone", "stone_bricks", "mossy_cobblestone",
                "mossy_stone_bricks", "cracked_stone_bricks", "smooth_stone", "deepslate",
                "polished_deepslate", "deepslate_bricks", "tuff", "calcite",
                "polished_calcite", "polished_calcite_bricks", "sandstone", "red_sandstone",
                "quartz_block", "bricks", "prismarine", "dark_prismarine", "end_stone_bricks",
                "blackstone", "sulfur", "polished_sulfur", "cinnabar", "polished_cinnabar",
                "packed_ice", "packed_ice_bricks", "snow_block", "snow_bricks"
        };
        for (String material : masonry) {
            Block base = byKey(material);
            if (base == AIR) continue;
            stairs(base.key + "_stairs", base.color, base.style);
            slab(base.key + "_slab", base.color, base.style);
            wall(base.key + "_wall", base.color, base.style);
        }

        String[] woods = {
                "oak_planks", "spruce_planks", "birch_planks", "jungle_planks",
                "acacia_planks", "dark_oak_planks", "mangrove_planks", "cherry_planks",
                "pale_oak_planks", "poplar_planks", "crimson_planks", "warped_planks"
        };
        for (String wood : woods) {
            Block base = byKey(wood);
            if (base == AIR) continue;
            stairs(base.key + "_stairs", base.color, TextureStyle.PLANK);
            slab(base.key + "_slab", base.color, TextureStyle.PLANK);
            fence(base.key.replace("_planks", "") + "_fence", base.color);
        }

        pane("glass_pane", GLASS.color);
        for (int i = 0; i < 16; i++) {
            String color = COLORS[i];
            int rgb = COLOR_RGB[i];
            stairs(color + "_wool_stairs", rgb, TextureStyle.WOOL);
            slab(color + "_wool_slab", rgb, TextureStyle.WOOL);
            stairs(color + "_concrete_stairs", rgb, TextureStyle.SOLID);
            slab(color + "_concrete_slab", rgb, TextureStyle.SOLID);
            pane(color + "_stained_glass_pane", rgb);
            fence(color + "_fence", rgb);
        }
    }

    static {
        // Block families measured in the reference client's block state list
        // (`tools/parity/read_client.py`): sixteen colours each, with the geometry the shape
        // table already supports, so they stay real blocks rather than placeholder entries.
        for (int i = 0; i < 16; i++) {
            String color = COLORS[i];
            int rgb = COLOR_RGB[i];
            new Block0(color + "_carpet", rgb, TextureStyle.WOOL, 0.1f, 0.1f)
                    .solid(false).opaque(false).cutout().shape(BlockShape.CARPET).build();
            new Block0(color + "_glazed_terracotta", rgb, TextureStyle.CRAFTED, 1.4f, 1.4f).build();
            new Block0(color + "_shulker_box", rgb, TextureStyle.CRAFTED, 2f, 2f).states(6).build();
        }
    }

    static {
        // Trapdoors and fence gates for every wood type, plus the iron and copper trapdoors.
        // Trapdoors and gates use the full 16 meta values: open, half or facing, as in
        // BlockGeometry. Wood gates and trapdoors share their plank colour.
        String[] woods = {
                "oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry",
                "pale_oak", "poplar", "bamboo", "crimson", "warped"
        };
        for (String wood : woods) {
            Block planks = byKey(wood + "_planks");
            if (planks == AIR) continue;
            door(wood + "_door", planks.color, TextureStyle.PLANK, 3f, 3f);
            trapdoor(wood + "_trapdoor", planks.color, TextureStyle.PLANK, 3f, 3f);
            fenceGate(wood + "_fence_gate", planks.color);
        }
        door("iron_door", 0xB8B8B8, TextureStyle.METAL, 5f, 5f);
        trapdoor("iron_trapdoor", 0xB8B8B8, TextureStyle.METAL, 5f, 6f);
        // Copper trapdoors: the unoxidised form and its three oxidation states, each waxed or not.
        String[] copperPrefix = {"", "exposed_", "weathered_", "oxidized_"};
        int[] copperColor = {0xC07550, 0xA97A5E, 0x8A9A7A, 0x4F8A72};
        for (int i = 0; i < copperPrefix.length; i++) {
            door(copperPrefix[i] + "copper_door", copperColor[i], TextureStyle.METAL, 3f, 6f);
            door("waxed_" + copperPrefix[i] + "copper_door", copperColor[i], TextureStyle.METAL, 3f, 6f);
            trapdoor(copperPrefix[i] + "copper_trapdoor", copperColor[i], TextureStyle.METAL, 3f, 6f);
            trapdoor("waxed_" + copperPrefix[i] + "copper_trapdoor", copperColor[i], TextureStyle.METAL, 3f, 6f);
            bars(copperPrefix[i] + "copper_bars", copperColor[i]);
            bars("waxed_" + copperPrefix[i] + "copper_bars", copperColor[i]);
            torch(copperPrefix[i] + "copper_torch", copperColor[i]);
            torch("waxed_" + copperPrefix[i] + "copper_torch", copperColor[i]);
        }
        bars("iron_bars", 0x8A8A8E);
        // Buttons and pressure plates for every wood type. A button is pressed by a tap; a
        // plate by standing on it, so it collides. The measured boxes are in BlockGeometry.
        for (String wood : woods) {
            Block planks = byKey(wood + "_planks");
            if (planks == AIR) continue;
            button(wood + "_button", planks.color, TextureStyle.PLANK);
            pressurePlate(wood + "_pressure_plate", planks.color, TextureStyle.PLANK);
        }
    }

    private Blocks() {
    }

    // ------------------------------------------------------------------ registration helpers

    private static BlockBuilder block(String key) {
        return new BlockBuilder(key);
    }

    private static Block stone(String key, int color, float hardness, float resistance) {
        return block(key).color(color).style(TextureStyle.GRAINY).hardness(hardness).resistance(resistance).build();
    }

    private static Block stoneBrick(String key, int color, float hardness, float resistance) {
        return block(key).color(color).style(TextureStyle.STONE_BRICK).hardness(hardness).resistance(resistance).build();
    }

    private static Block soil(String key, int color) {
        return block(key).color(color).style(TextureStyle.GRAINY).hardness(0.5f).resistance(0.5f).build();
    }

    private static Block ore(String key, int color, float hardness, float resistance) {
        return block(key).color(color).style(TextureStyle.ORE).hardness(hardness).resistance(resistance).build();
    }

    private static Block mineral(String key, int color) {
        return block(key).color(color).style(TextureStyle.METAL).hardness(5f).resistance(6f).build();
    }

    private static Block log(String key, int color) {
        return block(key).color(color).style(TextureStyle.LOG_SIDE).hardness(2f).resistance(2f).states(3).build();
    }

    private static Block planks(String key, int color) {
        return block(key).color(color).style(TextureStyle.PLANK).hardness(2f).resistance(3f).build();
    }

    private static Block leaves(String key, int color) {
        return block(key).color(color).style(TextureStyle.LEAVES).hardness(0.2f).resistance(0.2f)
                .opaque(false).cutout().states(2).build();
    }

    private static Block sapling(String key, int color) {
        return block(key).color(color).style(TextureStyle.PLANT).hardness(0f).resistance(0f)
                .plant().states(2).build();
    }

    private static Block plant(String key, int color) {
        return block(key).color(color).style(TextureStyle.PLANT).hardness(0f).resistance(0f).plant().build();
    }

    private static Block flower(String key, int color) {
        return block(key).color(color).style(TextureStyle.FLOWER).hardness(0f).resistance(0f).plant().build();
    }

    private static Block crop(String key, int color) {
        return block(key).color(color).style(TextureStyle.CROP).hardness(0f).resistance(0f).plant().states(8).build();
    }

    private static Block stairs(String key, int color, TextureStyle style) {
        return block(key).color(color).style(style).hardness(2f).resistance(3f).states(8)
                .opaque(false).cutout().shape(BlockShape.STAIRS).build();
    }

    private static Block slab(String key, int color, TextureStyle style) {
        return block(key).color(color).style(style).hardness(2f).resistance(3f).states(2)
                .opaque(false).cutout().shape(BlockShape.SLAB).build();
    }

    private static Block fence(String key, int color) {
        return block(key).color(color).style(TextureStyle.PLANK).hardness(2f).resistance(3f)
                .opaque(false).cutout().shape(BlockShape.FENCE).build();
    }

    private static Block trapdoor(String key, int color, TextureStyle style, float hardness, float resistance) {
        return block(key).color(color).style(style).hardness(hardness).resistance(resistance)
                .opaque(false).cutout().states(16).shape(BlockShape.TRAPDOOR).build();
    }

    /** A door occupies two cells; its panel is three pixels thick in the reference model. */
    private static Block door(String key, int color, TextureStyle style, float hardness, float resistance) {
        return block(key).color(color).style(style).hardness(hardness).resistance(resistance)
                .opaque(false).cutout().states(16).shape(BlockShape.DOOR).build();
    }

    private static Block fenceGate(String key, int color) {
        return block(key).color(color).style(TextureStyle.PLANK).hardness(2f).resistance(3f)
                .opaque(false).cutout().states(16).shape(BlockShape.FENCE_GATE).build();
    }

    /**
     * A button: drawn only, never solid, with the pressed bit and its attachment in the meta.
     * Wood buttons stay pressed 30 ticks, stone and blackstone 20, as the reference does.
     */
    private static Block button(String key, int color, TextureStyle style) {
        return block(key).color(color).style(style).hardness(0.5f).resistance(0.5f)
                .solid(false).opaque(false).cutout().states(16).shape(BlockShape.BUTTON).build();
    }

    /** A pressure plate: entities stand on it, so it collides 1/16 of a block high. */
    private static Block pressurePlate(String key, int color, TextureStyle style) {
        return block(key).color(color).style(style).hardness(0.5f).resistance(0.5f)
                .opaque(false).cutout().states(2).shape(BlockShape.PLATE).build();
    }

    /** A bed is two cells long, so it is placed as a pair and broken as a pair. */
    private static Block bed(String key, int color) {
        return block(key).color(color).style(TextureStyle.WOOL).hardness(0.2f).resistance(0.2f)
                .opaque(false).cutout().states(16).shape(BlockShape.BED).build();
    }

    /**
     * A banner in one of the two forms the reference has: standing on the floor with its pole, or
     * hanging flat against a wall. Both are drawn only, never solid, and both take the colour of
     * their wool. The reference measures no model for either, because a banner is drawn from its
     * block entity, so the shape is built from the geometry table instead.
     */
    private static Block banner(String key, int color, BlockShape shape) {
        return block(key).color(color).style(TextureStyle.WOOL).hardness(1f).resistance(1f)
                .solid(false).opaque(false).cutout().states(4).shape(shape).build();
    }

    /**
     * A candle: one to four of them in a cell, lit or not. Measured from the reference: two pixels
     * square, three, five or six pixels tall, with a flame at the top of each when lit.
     */
    private static Block candleBlock(String key, int color) {
        return block(key).color(color).style(TextureStyle.GRAINY).hardness(0.1f).resistance(0.1f)
                .solid(false).opaque(false).cutout().states(8).shape(BlockShape.CANDLE).build();
    }

    /** A candle on a cake: the cake plate collides, the candle above it does not. */
    private static Block cakeCandleBlock(String key, int color) {
        return block(key).color(color).style(TextureStyle.GRAINY).hardness(0.5f).resistance(0.5f)
                .opaque(false).cutout().states(2).shape(BlockShape.CANDLE_CAKE).build();
    }

    /**
     * A bars block: a two pixel post and a two pixel arm toward each neighbour, full height, all
     * measured from the reference templates. It is solid so nothing walks through it, while the
     * reference collides as the post and its arms rather than as a whole cell.
     */
    private static Block bars(String key, int color) {
        return block(key).color(color).style(TextureStyle.METAL).hardness(5f).resistance(6f)
                .opaque(false).cutout().shape(BlockShape.BARS).build();
    }

    /** A torch: the measured two by ten pixel post, lit and never solid. */
    private static Block torch(String key, int color) {
        return block(key).color(color).style(TextureStyle.CRAFTED).hardness(0f).resistance(0f)
                .solid(false).opaque(false).cutout().light(14).states(2)
                .shape(BlockShape.TORCH).build();
    }

    private static Block pane(String key, int color) {
        return block(key).color(color).style(TextureStyle.GLASS).hardness(0.3f).resistance(0.3f)
                .opaque(false).cutout().shape(BlockShape.PANE).build();
    }

    private static Block wall(String key, int color, TextureStyle style) {
        return block(key).color(color).style(style).hardness(2f).resistance(6f)
                .opaque(false).cutout().shape(BlockShape.WALL).build();
    }

    // ------------------------------------------------------------------ registry access

    static void register(Block block) {
        ALL.add(block);
        BY_KEY.put(block.key, block);
    }

    public static int count() {
        return ALL.size();
    }

    public static Block get(int id) {
        return id >= 0 && id < ALL.size() ? ALL.get(id) : AIR;
    }

    public static Block byKey(String key) {
        Block b = BY_KEY.get(key);
        return b == null ? AIR : b;
    }

    public static List<Block> all() {
        return Collections.unmodifiableList(ALL);
    }

    /**
     * Asserts registry invariants: unique keys, unique ids, air first, sane state counts.
     * Called once at start up so a broken data table fails loudly instead of silently.
     */
    public static void audit() {
        if (get(0) != AIR) throw new IllegalStateException("air must be block id 0");
        if (BY_KEY.size() != ALL.size()) throw new IllegalStateException("duplicate block key");
        for (int i = 0; i < ALL.size(); i++) {
            Block b = ALL.get(i);
            if (b.id != i) throw new IllegalStateException("block id mismatch for " + b.key);
            if (b.key == null || b.key.isEmpty()) throw new IllegalStateException("block without key at " + i);
            if (b.states < 1 || b.states > Block.MAX_STATES) throw new IllegalStateException("bad states for " + b.key);
            if (b.collisionHeight < 0f || b.collisionHeight > 1f) {
                throw new IllegalStateException("bad collision height for " + b.key);
            }
            if (b.solid && !b.opaque && !b.cutout && !b.liquid) {
                throw new IllegalStateException("transparent solid block needs cutout: " + b.key);
            }
        }
    }

    /** Shorthand for {@link #block(String)} when a full builder chain is not needed. */
    private static final class Block0 {
        private final BlockBuilder inner;

        Block0(String key, int color, TextureStyle style, float hardness, float resistance) {
            inner = block(key).color(color).style(style).hardness(hardness).resistance(resistance);
        }

        Block0 solid(boolean v) { inner.solid(v); return this; }
        Block0 opaque(boolean v) { inner.opaque(v); return this; }
        Block0 cutout() { inner.cutout(); return this; }
        Block0 liquid() { inner.liquid(); return this; }
        Block0 gravity() { inner.gravity(); return this; }
        Block0 replaceable() { inner.replaceable(); return this; }
        Block0 light(int v) { inner.light(v); return this; }
        Block0 states(int v) { inner.states(v); return this; }
        Block0 shape(BlockShape v) { inner.shape(v); return this; }
        Block build() { return inner.build(); }
    }
}
