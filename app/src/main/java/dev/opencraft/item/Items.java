package dev.opencraft.item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.opencraft.world.Blocks;

/**
 * The item registry.
 *
 * <p>Items cover every item form of the reference version: block items (something that can be
 * placed), tools with tier/speed/durability, armour, food, projectiles, buckets and crafting
 * materials. Tool and armour families are generated from their material table so a family
 * cannot accidentally ship with a missing member.</p>
 */
public final class Items {

    private static final List<Item> ALL = new ArrayList<>();
    private static final Map<String, Item> BY_KEY = new HashMap<>();

    /** An item prototype. Immutable once registered. */
    public static final class Item {
        public final int id;
        public final String key;
        public final String name;
        public final int maxStack;
        public final int durability;
        /** pickaxe, axe, shovel, hoe, sword, shears, bow, trident, shield or null. */
        public final String tool;
        /** Harvest level (0 hand, 1 wood/gold, 2 stone, 3 iron, 4 diamond, 5 netherite). */
        public final int tier;
        /** Mining speed multiplier of this tool. */
        public final float speed;
        /** Attack damage in half hearts. */
        public final float attack;
        /** Hunger points restored, 0 for non food. */
        public final int food;
        /** Block this item places, 0 when it is not a block item. */
        public final int blockId;
        /** Armour slot 0 helmet, 1 chest, 2 legs, 3 boots, -1 not armour. */
        public final int armorSlot;
        /** Armour points. */
        public final int armorPoints;
        /** Enchantability of the item, drives the enchanting table later on. */
        public final int enchantability;

        Item(int id, String key, String name, int maxStack, int durability, String tool, int tier,
             float speed, float attack, int food, int blockId, int armorSlot, int armorPoints,
             int enchantability) {
            this.id = id;
            this.key = key;
            this.name = name;
            this.maxStack = maxStack;
            this.durability = durability;
            this.tool = tool;
            this.tier = tier;
            this.speed = speed;
            this.attack = attack;
            this.food = food;
            this.blockId = blockId;
            this.armorSlot = armorSlot;
            this.armorPoints = armorPoints;
            this.enchantability = enchantability;
        }

        public boolean isBlockItem() {
            return blockId != 0;
        }

        public boolean isTool() {
            return tool != null;
        }

        public boolean isArmor() {
            return armorSlot >= 0;
        }

        @Override
        public String toString() {
            return key;
        }
    }

    // ------------------------------------------------------------------ materials

    public static final Item STICK = mat("stick", 64);
    public static final Item COAL = mat("coal", 64);
    public static final Item CHARCOAL = mat("charcoal", 64);
    public static final Item RAW_IRON = mat("raw_iron", 64);
    public static final Item IRON_INGOT = mat("iron_ingot", 64);
    public static final Item IRON_NUGGET = mat("iron_nugget", 64);
    public static final Item RAW_COPPER = mat("raw_copper", 64);
    public static final Item COPPER_INGOT = mat("copper_ingot", 64);
    public static final Item RAW_GOLD = mat("raw_gold", 64);
    public static final Item GOLD_INGOT = mat("gold_ingot", 64);
    public static final Item GOLD_NUGGET = mat("gold_nugget", 64);
    public static final Item DIAMOND = mat("diamond", 64);
    public static final Item EMERALD = mat("emerald", 64);
    public static final Item LAPIS_LAZULI = mat("lapis_lazuli", 64);
    public static final Item REDSTONE = mat("redstone", 64);
    public static final Item QUARTZ = mat("quartz", 64);
    public static final Item AMETHYST_SHARD = mat("amethyst_shard", 64);
    public static final Item NETHERITE_SCRAP = mat("netherite_scrap", 64);
    public static final Item NETHERITE_INGOT = mat("netherite_ingot", 64);
    public static final Item FLINT = mat("flint", 64);
    public static final Item STRING = mat("string", 64);
    public static final Item FEATHER = mat("feather", 64);
    public static final Item GUNPOWDER = mat("gunpowder", 64);
    public static final Item LEATHER = mat("leather", 64);
    public static final Item BONE = mat("bone", 64);
    public static final Item BONE_MEAL = mat("bone_meal", 64);
    public static final Item CLAY_BALL = mat("clay_ball", 64);
    public static final Item BRICK = mat("brick", 64);
    public static final Item PAPER = mat("paper", 64);
    public static final Item BOOK = mat("book", 64);
    public static final Item SLIME_BALL = mat("slime_ball", 64);
    public static final Item GLOWSTONE_DUST = mat("glowstone_dust", 64);
    public static final Item BLAZE_ROD = mat("blaze_rod", 64);
    public static final Item ENDER_PEARL = mat("ender_pearl", 16);
    public static final Item ENDER_EYE = mat("ender_eye", 64);
    public static final Item GHAST_TEAR = mat("ghast_tear", 64);
    public static final Item MAGMA_CREAM = mat("magma_cream", 64);
    public static final Item SUGAR = mat("sugar", 64);
    public static final Item EGG = mat("egg", 16);
    public static final Item WHEAT = mat("wheat", 64);
    public static final Item WHEAT_SEEDS = mat("wheat_seeds", 64);
    public static final Item BEETROOT_SEEDS = mat("beetroot_seeds", 64);
    public static final Item MELON_SEEDS = mat("melon_seeds", 64);
    public static final Item PUMPKIN_SEEDS = mat("pumpkin_seeds", 64);
    public static final Item NETHER_WART_ITEM = mat("nether_wart", 64);
    public static final Item SNOWBALL = mat("snowball", 16);
    public static final Item ICE_BALL = mat("ice_ball", 16);
    public static final Item HONEYCOMB = mat("honeycomb", 64);
    public static final Item HONEY_BOTTLE = mat("honey_bottle", 16);
    public static final Item PHANTOM_MEMBRANE = mat("phantom_membrane", 64);
    public static final Item NAUTILUS_SHELL = mat("nautilus_shell", 64);
    public static final Item PRISMARINE_SHARD = mat("prismarine_shard", 64);
    public static final Item PRISMARINE_CRYSTALS = mat("prismarine_crystals", 64);
    public static final Item INK_SAC = mat("ink_sac", 64);

    // ------------------------------------------------------------------ food

    public static final Item APPLE = food("apple", 4);
    public static final Item GOLDEN_APPLE = food("golden_apple", 4);
    public static final Item ENCHANTED_GOLDEN_APPLE = food("enchanted_golden_apple", 4);
    public static final Item BREAD = food("bread", 5);
    public static final Item COOKIE = food("cookie", 2);
    public static final Item CAKE = food("cake", 2);
    public static final Item PUMPKIN_PIE = food("pumpkin_pie", 8);
    public static final Item MUSHROOM_STEW = food("mushroom_stew", 6);
    public static final Item BEETROOT_SOUP = food("beetroot_soup", 6);
    public static final Item RABBIT_STEW = food("rabbit_stew", 10);
    public static final Item COOKED_PORKCHOP = food("cooked_porkchop", 8);
    public static final Item PORKCHOP = food("porkchop", 3);
    public static final Item COOKED_BEEF = food("cooked_beef", 8);
    public static final Item BEEF = food("beef", 3);
    public static final Item COOKED_CHICKEN = food("cooked_chicken", 6);
    public static final Item CHICKEN = food("chicken", 2);
    public static final Item ROTTEN_FLESH = food("rotten_flesh", 4);
    public static final Item COOKED_MUTTON = food("cooked_mutton", 6);
    public static final Item MUTTON = food("mutton", 2);
    public static final Item COOKED_RABBIT = food("cooked_rabbit", 5);
    public static final Item RABBIT = food("rabbit", 3);
    public static final Item COOKED_COD = food("cooked_cod", 5);
    public static final Item COD = food("cod", 2);
    public static final Item COOKED_SALMON = food("cooked_salmon", 6);
    public static final Item SALMON = food("salmon", 2);
    public static final Item TROPICAL_FISH = food("tropical_fish", 1);
    public static final Item PUFFERFISH = food("pufferfish", 1);
    public static final Item CARROT = food("carrot", 3);
    public static final Item GOLDEN_CARROT = food("golden_carrot", 6);
    public static final Item POTATO = food("potato", 1);
    public static final Item BAKED_POTATO = food("baked_potato", 5);
    public static final Item POISONOUS_POTATO = food("poisonous_potato", 2);
    public static final Item BEETROOT = food("beetroot", 1);
    public static final Item SWEET_BERRIES = food("sweet_berries", 2);
    public static final Item GLOW_BERRIES = food("glow_berries", 2);
    public static final Item MELON_SLICE = food("melon_slice", 2);
    public static final Item DRIED_KELP = food("dried_kelp", 1);
    public static final Item CHORUS_FRUIT = food("chorus_fruit", 4);

    // ------------------------------------------------------------------ utility and combat

    public static final Item BUCKET = stack("bucket", 16);
    public static final Item WATER_BUCKET = stack("water_bucket", 1);
    public static final Item LAVA_BUCKET = stack("lava_bucket", 1);
    public static final Item MILK_BUCKET = stack("milk_bucket", 1);
    public static final Item GLASS_BOTTLE = stack("glass_bottle", 64);
    public static final Item BOW = tool("bow", null, 0, 0, 384, 1f, 1f);
    public static final Item CROSSBOW = tool("crossbow", null, 0, 0, 465, 1f, 1f);
    public static final Item ARROW = stack("arrow", 64);
    public static final Item SPECTRAL_ARROW = stack("spectral_arrow", 64);
    public static final Item TIPPED_ARROW = stack("tipped_arrow", 64);
    public static final Item TRIDENT = tool("trident", null, 0, 0, 250, 1f, 9f);
    public static final Item SHIELD = tool("shield", null, 0, 0, 336, 1f, 0f);
    public static final Item SHEARS = tool("shears", "shears", 0, 1, 238, 5f, 1f);
    public static final Item FLINT_AND_STEEL = tool("flint_and_steel", null, 0, 0, 64, 1f, 0f);
    public static final Item FISHING_ROD = tool("fishing_rod", null, 0, 0, 64, 1f, 0f);
    public static final Item COMPASS = stack("compass", 1);
    public static final Item CLOCK = stack("clock", 1);
    public static final Item MAP = stack("map", 1);
    public static final Item NAME_TAG = stack("name_tag", 1);
    public static final Item SADDLE = stack("saddle", 1);
    public static final Item LEAD = stack("lead", 1);
    public static final Item TOTEM_OF_UNDYING = stack("totem_of_undying", 1);
    public static final Item END_CRYSTAL = stack("end_crystal", 64);
    public static final Item ELYTRA = tool("elytra", null, 0, 0, 432, 1f, 0f);
    public static final Item SPYGLASS = stack("spyglass", 1);
    public static final Item BRUSH = tool("brush", null, 0, 0, 64, 1f, 0f);
    public static final Item FIREWORK_ROCKET = stack("firework_rocket", 64);
    public static final Item FIREWORK_STAR = stack("firework_star", 64);
    public static final Item ENCHANTED_BOOK = stack("enchanted_book", 1);
    public static final Item WRITTEN_BOOK = stack("written_book", 1);
    public static final Item KNOWLEDGE_BOOK = stack("knowledge_book", 1);
    public static final Item POTION = stack("potion", 1);
    public static final Item SPLASH_POTION = stack("splash_potion", 1);
    public static final Item LINGERING_POTION = stack("lingering_potion", 1);
    public static final Item EXPERIENCE_BOTTLE = stack("experience_bottle", 64);

    // ------------------------------------------------------------------ generated families

    static {
        toolFamily("wooden", 0, 2f, 59);
        toolFamily("stone", 1, 4f, 131);
        toolFamily("iron", 2, 6f, 250);
        toolFamily("golden", 1, 12f, 32);
        toolFamily("diamond", 3, 8f, 1561);
        toolFamily("netherite", 4, 9f, 2031);

        armorFamily("leather", 1, 5, 0.9f);
        armorFamily("chainmail", 2, 15, 1.0f);
        armorFamily("iron", 2, 15, 1.1f);
        armorFamily("golden", 1, 25, 1.2f);
        armorFamily("diamond", 3, 10, 1.3f);
        armorFamily("netherite", 4, 15, 1.4f);

        // Every block with a full cube model gets a matching block item.
        blockItems();
    }

    private Items() {
    }

    // ------------------------------------------------------------------ builders

    private static Item register(String key, int maxStack, int durability, String tool, int tier,
                                float speed, float attack, int food, int blockId, int armorSlot,
                                int armorPoints, int enchantability) {
        Item item = new Item(ALL.size(), key, titleCase(key), maxStack, durability, tool, tier, speed,
                attack, food, blockId, armorSlot, armorPoints, enchantability);
        ALL.add(item);
        BY_KEY.put(key, item);
        return item;
    }

    private static Item mat(String key, int maxStack) {
        return register(key, maxStack, 0, null, 0, 1f, 0f, 0, 0, -1, 0, 0);
    }

    private static Item stack(String key, int maxStack) {
        return register(key, maxStack, 0, null, 0, 1f, 0f, 0, 0, -1, 0, 0);
    }

    private static Item food(String key, int hunger) {
        return register(key, 64, 0, null, 0, 1f, 0f, hunger, 0, -1, 0, 0);
    }

    private static Item tool(String key, String type, int tier, int blockTier, int durability,
                             float speed, float attack) {
        return register(key, 1, durability, type, tier, speed, attack, 0, 0, -1, 0, 0);
    }

    private static Item armor(String key, int slot, int points, int durability, int enchantability) {
        return register(key, 1, durability, null, 0, 1f, 0f, 0, 0, slot, points, enchantability);
    }

    private static Item blockItem(String blockKey) {
        int id = Blocks.byKey(blockKey).id;
        return register(blockKey, 64, 0, null, 0, 1f, 0f, 0, id, -1, 0, 0);
    }

    private static void toolFamily(String material, int tier, float speed, int durability) {
        register(material + "_pickaxe", 1, durability, "pickaxe", tier, speed, 1f, 0, 0, -1, 0, 15);
        register(material + "_axe", 1, durability, "axe", tier, speed, 3f, 0, 0, -1, 0, 15);
        register(material + "_shovel", 1, durability, "shovel", tier, speed, 1.5f, 0, 0, -1, 0, 15);
        register(material + "_hoe", 1, durability, "hoe", tier, speed, 1f, 0, 0, -1, 0, 15);
        register(material + "_sword", 1, durability, "sword", tier, speed, 4f, 0, 0, -1, 0, 15);
    }

    private static void armorFamily(String material, int tier, int enchantability, float factor) {
        int base = tier <= 1 ? 55 : tier == 2 ? 165 : tier == 3 ? 363 : 407;
        register(material + "_helmet", 1, (int) (base * factor), null, 0, 1f, 0f, 0, 0, 0, tier == 1 ? 1 : 2, enchantability);
        register(material + "_chestplate", 1, (int) (base * factor * 1.4f), null, 0, 1f, 0f, 0, 0, 1, tier == 1 ? 3 : tier == 2 ? 5 : 8, enchantability);
        register(material + "_leggings", 1, (int) (base * factor * 1.3f), null, 0, 1f, 0f, 0, 0, 2, tier == 1 ? 2 : tier == 2 ? 4 : 6, enchantability);
        register(material + "_boots", 1, (int) (base * factor * 1.1f), null, 0, 1f, 0f, 0, 0, 3, tier == 1 ? 1 : 2, enchantability);
    }

    /**
     * Registers a placeable item for every block the reference has an item for. A wall banner is
     * the one form without one: the reference places it by hanging a banner on a wall.
     */
    private static void blockItems() {
        for (int i = 1; i < Blocks.count(); i++) {
            dev.opencraft.world.Block block = Blocks.get(i);
            if (BY_KEY.containsKey(block.key)) continue;
            if (block.shape == dev.opencraft.world.BlockShape.WALL_BANNER) continue;
            register(block.key, 64, 0, null, 0, 1f, 0f, 0, block.id, -1, 0, 0);
        }
    }

    // ------------------------------------------------------------------ access

    public static int count() {
        return ALL.size();
    }

    public static Item get(int id) {
        return id >= 0 && id < ALL.size() ? ALL.get(id) : null;
    }

    public static Item byKey(String key) {
        return BY_KEY.get(key);
    }

    /**
     * The item a broken block drops. It is the block's own item, except for the wall banner: the
     * reference has no item for it and drops the standing banner the wall form was made from.
     */
    public static Item dropFor(String blockKey) {
        Item item = BY_KEY.get(blockKey);
        if (item == null && blockKey.endsWith("_wall_banner")) {
            item = BY_KEY.get(blockKey.replace("_wall_banner", "_banner"));
        }
        return item;
    }

    public static List<Item> all() {
        return Collections.unmodifiableList(ALL);
    }

    private static String titleCase(String key) {
        StringBuilder sb = new StringBuilder(key.length());
        boolean upper = true;
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (c == '_') {
                sb.append(' ');
                upper = true;
            } else {
                sb.append(upper ? Character.toUpperCase(c) : c);
                upper = false;
            }
        }
        return sb.toString();
    }
}
