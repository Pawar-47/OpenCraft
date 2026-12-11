package dev.opencraft.crafting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.opencraft.item.ItemStack;
import dev.opencraft.item.Items;

/**
 * The crafting recipe registry.
 *
 * <p>Every recipe is data: wood conversions, tools, armour, utility blocks and the storage
 * block round trip (nine ingots to a block and back). Recipes are looked up by matching the
 * crafting grid, and the first match wins, as in the reference version.</p>
 */
public final class Recipes {

    private static final List<Recipe> ALL = new ArrayList<>();

    static {
        String[] logs = {
                "oak_log", "spruce_log", "birch_log", "jungle_log",
                "acacia_log", "dark_oak_log", "mangrove_log", "cherry_log"
        };
        String[] planks = {
                "oak_planks", "spruce_planks", "birch_planks", "jungle_planks",
                "acacia_planks", "dark_oak_planks", "mangrove_planks", "cherry_planks"
        };

        for (int i = 0; i < logs.length; i++) {
            int log = item(logs[i]);
            int plank = item(planks[i]);
            shaped(new String[]{"#"}, keys('#', log), plank, 4);
        }

        int anyPlanks = item("oak_planks");
        shaped(new String[]{"#", "#"}, keys('#', anyPlanks), item("stick"), 4);
        shaped(new String[]{"##", "##"}, keys('#', anyPlanks), item("crafting_table"), 1);
        shaped(new String[]{"###", "# #", "###"}, keys('#', item("cobblestone")), item("furnace"), 1);
        shaped(new String[]{"###", "# #", "###"}, keys('#', anyPlanks), item("chest"), 1);
        shaped(new String[]{"# #", " # "}, keys('#', Items.IRON_INGOT.id), item("bucket"), 1);

        Map<Character, Integer> torchKey = new HashMap<>();
        torchKey.put('#', Items.COAL.id);
        torchKey.put('|', item("stick"));
        shaped(new String[]{"#", "|"}, torchKey, item("torch"), 4);

        shaped(new String[]{"# #", "###", "# #"}, keys('#', item("stick")), item("ladder"), 3);
        shaped(new String[]{"###", "###", "###"}, keys('#', item("oak_planks")), item("bookshelf"), 1);
        shaped(new String[]{"###"}, keys('#', Items.WHEAT.id), Items.BREAD.id, 1);
        shaped(new String[]{"##", "##"}, keys('#', Items.STRING.id), item("white_wool"), 1);

        // tool families for each tool material tier
        String[][] toolMaterials = {
                {"wooden", "oak_planks"},
                {"stone", "cobblestone"},
                {"iron", "iron_ingot"},
                {"golden", "gold_ingot"},
                {"diamond", "diamond"},
                {"netherite", "netherite_ingot"}
        };
        for (String[] material : toolMaterials) {
            int mat = item(material[1]);
            String tier = material[0];
            Map<Character, Integer> withStick = new HashMap<>();
            withStick.put('#', mat);
            withStick.put('|', item("stick"));

            shaped(new String[]{"###", " | ", " | "}, withStick, item(tier + "_pickaxe"), 1);
            shaped(new String[]{"##", "#|", " |"}, withStick, item(tier + "_axe"), 1);
            shaped(new String[]{"#", "|", "|"}, withStick, item(tier + "_shovel"), 1);
            shaped(new String[]{"##", " |", " |"}, withStick, item(tier + "_hoe"), 1);
            shaped(new String[]{"#", "#", "|"}, withStick, item(tier + "_sword"), 1);
        }

        // armour families, which have their own material list (chainmail is not craftable)
        String[][] armorMaterials = {
                {"leather", "leather"},
                {"iron", "iron_ingot"},
                {"golden", "gold_ingot"},
                {"diamond", "diamond"},
                {"netherite", "netherite_ingot"}
        };
        for (String[] material : armorMaterials) {
            String tier = material[0];
            Map<Character, Integer> two = keys('#', item(material[1]));

            shaped(new String[]{"###", "# #"}, two, item(tier + "_helmet"), 1);
            shaped(new String[]{"# #", "###", "###"}, two, item(tier + "_chestplate"), 1);
            shaped(new String[]{"###", "# #", "# #"}, two, item(tier + "_leggings"), 1);
            shaped(new String[]{"# #", "# #"}, two, item(tier + "_boots"), 1);
        }

        // storage blocks and the round trip back to ingots
        String[][] storage = {
                {"iron_ingot", "iron_block", "9"},
                {"gold_ingot", "gold_block"},
                {"diamond", "diamond_block"},
                {"emerald", "emerald_block"},
                {"coal", "coal_block"},
                {"redstone", "redstone_block"},
                {"lapis_lazuli", "lapis_block"},
                {"netherite_ingot", "netherite_block"},
                {"copper_ingot", "copper_block"},
                {"quartz", "quartz_block"},
                {"amethyst_shard", "amethyst_block"},
                {"raw_iron", "raw_iron_block"},
                {"raw_gold", "raw_gold_block"},
                {"raw_copper", "raw_copper_block"}
        };
        for (String[] entry : storage) {
            int ingot = item(entry[0]);
            int block = item(entry[1]);
            shaped(new String[]{"###", "###", "###"}, keys('#', ingot), block, 1);
            shapeless(ingot, 9, block);
        }

        // block conversions with a crafting equivalent in the reference version
        shaped(new String[]{"##", "##"}, keys('#', Items.CLAY_BALL.id), item("bricks"), 1);
        shaped(new String[]{"##", "##"}, keys('#', item("stone")), item("stone_bricks"), 4);
        shaped(new String[]{"#", "#"}, keys('#', item("sandstone")), item("sandstone"), 1);

        // doors of the wood and metal families: trapdoors make two, gates one. Bamboo has no
        // planks in the registry yet, so its trapdoor and gate have no recipe here.
        String[] trapdoorWoods = {
                "oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry",
                "pale_oak", "poplar", "crimson", "warped"
        };
        for (String wood : trapdoorWoods) {
            int plank = item(wood + "_planks");
            shaped(new String[]{"###", "###"}, keys('#', plank), item(wood + "_trapdoor"), 2);
            shaped(new String[]{"#W#", "#W#"}, woodGateKeys(plank), item(wood + "_fence_gate"), 1);
        }
        shaped(new String[]{"##", "##"}, keys('#', Items.IRON_INGOT.id), item("iron_trapdoor"), 1);
        // Copper trapdoors oxidise in four stages and each stage can be waxed with honeycomb.
        String[] copperPrefix = {"", "exposed_", "weathered_", "oxidized_"};
        for (String prefix : copperPrefix) {
            String plain = prefix + "copper_trapdoor";
            if (prefix.isEmpty()) {
                shaped(new String[]{"##", "##"}, keys('#', Items.COPPER_INGOT.id), item(plain), 1);
            }
            shapeless(item("waxed_" + plain), 1, item(plain), Items.HONEYCOMB.id);
        }

        // Switches, as the reference measures them: a button takes one plank, stone or
        // polished blackstone, a plate two of the same material.
        String[] switchWoods = {
                "oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry",
                "pale_oak", "poplar", "crimson", "warped", "bamboo"
        };
        for (String wood : switchWoods) {
            int material = item(wood + "_planks");
            shapeless(item(wood + "_button"), 1, material);
            shaped(new String[]{"##"}, keys('#', material), item(wood + "_pressure_plate"), 1);
        }
        shapeless(item("stone_button"), 1, item("stone"));
        shaped(new String[]{"##"}, keys('#', item("stone")), item("stone_pressure_plate"), 1);
        // The blackstone family is registered as bricks and chiselled forms, so the plain
        // polished block is only a recipe ingredient when it exists.
        Items.Item polishedBlackstone = Items.byKey("polished_blackstone");
        if (polishedBlackstone != null) {
            shapeless(item("polished_blackstone_button"), 1, polishedBlackstone.id);
            shaped(new String[]{"##"}, keys('#', polishedBlackstone.id),
                    item("polished_blackstone_pressure_plate"), 1);
        }
        shaped(new String[]{"##"}, keys('#', Items.GOLD_INGOT.id),
                item("light_weighted_pressure_plate"), 1);
        shaped(new String[]{"##"}, keys('#', Items.IRON_INGOT.id),
                item("heavy_weighted_pressure_plate"), 1);

        // Doors, measured from the reference: a 2x3 of the material gives three doors.
        for (String wood : switchWoods) {
            shaped(new String[]{"##", "##", "##"}, keys('#', item(wood + "_planks")),
                    item(wood + "_door"), 3);
        }
        shaped(new String[]{"##", "##", "##"}, keys('#', Items.IRON_INGOT.id), item("iron_door"), 3);
        shaped(new String[]{"##", "##", "##"}, keys('#', Items.COPPER_INGOT.id),
                item("copper_door"), 3);
        String[] copperStates = {"exposed_", "weathered_", "oxidized_"};
        for (String state : copperStates) {
            shaped(new String[]{"##", "##", "##"}, keys('#', Items.COPPER_INGOT.id),
                    item(state + "copper_door"), 3);
            shapeless(item("waxed_" + state + "copper_door"), 1,
                    item(state + "copper_door"), Items.HONEYCOMB.id);
        }
        shapeless(item("waxed_copper_door"), 1, item("copper_door"), Items.HONEYCOMB.id);

        // A cake, measured from the reference: three milk buckets over sugar, an egg and sugar,
        // over three wheat.
        Map<Character, Integer> cakeKeys = new HashMap<>();
        cakeKeys.put('A', Items.MILK_BUCKET.id);
        cakeKeys.put('B', Items.SUGAR.id);
        cakeKeys.put('C', Items.WHEAT.id);
        cakeKeys.put('E', Items.EGG.id);
        shaped(new String[]{"AAA", "BEB", "CCC"}, cakeKeys, item("cake"), 1);

        // Bars, measured from the reference: two rows of three iron ingots make sixteen bars.
        shaped(new String[]{"###", "###"}, keys('#', Items.IRON_INGOT.id), item("iron_bars"), 16);

        // Candles, measured from the reference: a string over a honeycomb makes one candle.
        shaped(new String[]{"S", "H"},
                keys('S', Items.STRING.id, 'H', Items.HONEYCOMB.id), item("candle"), 1);

        // Beds, measured from the reference: three wool of the colour over three planks.
        String[] dyeColors = {
                "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
        };
        for (String color : dyeColors) {
            shaped(new String[]{"###", "XXX"},
                    keys('#', item(color + "_wool"), 'X', anyPlanks), item(color + "_bed"), 1);
        }

        // Banners, measured from the reference: six wool of the colour over a stick.
        int stick = item("stick");
        for (String color : dyeColors) {
            shaped(new String[]{"###", "###", " | "},
                    keys('#', item(color + "_wool"), '|', stick), item(color + "_banner"), 1);
        }
    }

    private Recipes() {
    }

    private static void shaped(String[] pattern, Map<Character, Integer> key, int resultId, int count) {
        ALL.add(Recipe.shaped(pattern, key, resultId, count));
    }

    private static void shapeless(int resultId, int count, int... ingredients) {
        ALL.add(Recipe.shapeless(resultId, count, ingredients));
    }

    private static Map<Character, Integer> keys(char symbol, int itemId, char second, int secondId) {
        Map<Character, Integer> map = keys(symbol, itemId);
        map.put(second, secondId);
        return map;
    }

    private static Map<Character, Integer> keys(char symbol, int itemId) {
        Map<Character, Integer> map = new HashMap<>();
        map.put(symbol, itemId);
        return map;
    }

    /** The fence gate key: a stick between two planks, as the reference recipe lists it. */
    private static Map<Character, Integer> woodGateKeys(int plank) {
        Map<Character, Integer> map = new HashMap<>();
        map.put('#', item("stick"));
        map.put('W', plank);
        return map;
    }

    private static int item(String key) {
        Items.Item item = Items.byKey(key);
        if (item == null) throw new IllegalStateException("recipe references unknown item " + key);
        return item.id;
    }

    /** @return the crafted stack for this grid, or null when no recipe matches */
    public static ItemStack craft(ItemStack[] grid) {
        for (Recipe recipe : ALL) {
            ItemStack result = recipe.match(grid);
            if (result != null) return result;
        }
        return null;
    }

    public static List<Recipe> all() {
        return Collections.unmodifiableList(ALL);
    }
}
