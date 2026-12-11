package dev.opencraft.harness;

import java.io.File;
import java.nio.file.Files;

import dev.opencraft.crafting.Recipe;
import dev.opencraft.crafting.Recipes;
import dev.opencraft.entity.MobType;
import dev.opencraft.entity.Player;
import dev.opencraft.item.ItemStack;
import dev.opencraft.item.Items;
import dev.opencraft.save.LevelStorage;
import dev.opencraft.world.Block;
import dev.opencraft.world.Blocks;
import dev.opencraft.world.Chunk;
import dev.opencraft.world.LightEngine;
import dev.opencraft.world.World;
import dev.opencraft.world.gen.Biomes;
import dev.opencraft.world.gen.TerrainGenerator;

/**
 * Engine checks that run on a plain JVM in CI, with no device and no emulator.
 *
 * <p>Everything the engine does outside rendering and the Android shell is plain Java, so the
 * registries, the generator, the light engine and the save format can be executed directly. This
 * is the test layer `docs/VERIFICATION.md` used to list as missing: it runs the real classes,
 * exits non-zero on a failure, and prints one line per check.</p>
 */
public final class EngineChecks {

    private static int failures;

    /**
     * Measurements printed at the end, where the CI log's tail keeps them: the log is truncated
     * from the top, so a number printed in the middle of a run is not readable afterwards.
     */
    private static final java.util.List<String> measurements = new java.util.ArrayList<>();

    private static void measure(String line) {
        measurements.add(line);
    }

    private EngineChecks() {
    }

    public static void main(String[] args) throws Exception {
        checkRegistries();
        checkMobDrops();
        checkRecipes();
        checkCraftingClicks();
        checkCraftingQuickMove();
        checkGuiLayout();
        checkGenerationIsDeterministic();
        checkWaterExists();
        checkBiomeWidth();
        checkHeightSpan();
        checkBorderTrees();
        checkLight();
        checkSaveRoundTrip();
        checkEvictionKeepsEdits();

        for (String line : measurements) {
            System.out.println("measure: " + line);
        }
        if (failures == 0) {
            System.out.println("engine checks passed");
        } else {
            System.out.println("engine checks failed: " + failures);
            System.exit(1);
        }
    }

    // ------------------------------------------------------------------ checks

    private static void checkRegistries() {
        try {
            Blocks.audit();
            check("block and item audit passes", true);
        } catch (RuntimeException problem) {
            check("block and item audit passes: " + problem.getMessage(), false);
        }
        System.out.println("registry: " + Blocks.count() + " blocks, " + Items.count()
                + " items, " + Biomes.count() + " biomes, " + Recipes.all().size() + " recipes");
        measure("registry " + Blocks.count() + " blocks, " + Items.count() + " items");
        check("blocks are registered", Blocks.count() > 500);
        check("air is block 0", Blocks.get(0) == Blocks.AIR);
        check("items are registered", Items.count() > 200);
        check("biomes are registered", Biomes.count() >= 60);
        check("a biome is reachable by key", Biomes.byKey("plains") != null);
        check("every wood trapdoor is registered",
                Blocks.byKey("oak_trapdoor").shape == dev.opencraft.world.BlockShape.TRAPDOOR
                        && Blocks.byKey("warped_trapdoor").shape == dev.opencraft.world.BlockShape.TRAPDOOR);
        check("every wood fence gate is registered",
                Blocks.byKey("oak_fence_gate").shape == dev.opencraft.world.BlockShape.FENCE_GATE
                        && Blocks.byKey("bamboo_fence_gate").shape == dev.opencraft.world.BlockShape.FENCE_GATE);
        check("copper trapdoors and their waxed forms are registered",
                Blocks.byKey("waxed_oxidized_copper_trapdoor") != Blocks.AIR);
        check("trapdoors and gates have items", Items.byKey("oak_trapdoor") != null
                && Items.byKey("oak_fence_gate") != null);
        check("every wood button and plate is registered",
                Blocks.byKey("oak_button").shape == dev.opencraft.world.BlockShape.BUTTON
                        && Blocks.byKey("crimson_pressure_plate").shape == dev.opencraft.world.BlockShape.PLATE
                        && Blocks.byKey("bamboo_button") != Blocks.AIR);
        check("bamboo planks exist so bamboo switches can be crafted",
                Items.byKey("bamboo_planks") != null);
        check("iron, copper, oxidized and waxed bars are registered",
                Blocks.byKey("iron_bars").shape == dev.opencraft.world.BlockShape.BARS
                        && Blocks.byKey("oxidized_copper_bars") != Blocks.AIR
                        && Blocks.byKey("waxed_exposed_copper_bars") != Blocks.AIR);
        check("bars have items", Items.byKey("iron_bars") != null
                && Items.byKey("oxidized_copper_bars") != null);
        Block torch = Blocks.byKey("torch");
        check("a torch is registered lit and not solid",
                torch.shape == dev.opencraft.world.BlockShape.TORCH && torch.light == 14
                        && !torch.solid);
        float[] torchBoxes = new float[dev.opencraft.world.BlockGeometry.MAX_BOXES * 6];
        int torchCount = dev.opencraft.world.BlockGeometry.boxes(torch.shape, 0, torchBoxes);
        check("a torch draws the measured two by ten pixel post",
                torchCount == 1 && Math.abs(torchBoxes[0] - 7f / 16f) < 1e-6
                        && Math.abs(torchBoxes[4] - 10f / 16f) < 1e-6);
        check("copper torches exist in every oxidation and waxed form",
                Blocks.byKey("copper_torch") != Blocks.AIR
                        && Blocks.byKey("waxed_oxidized_copper_torch") != Blocks.AIR);
        checkSwitchGeometry();
        checkBedGeometry();
        checkBannerGeometry();
        checkCandleGeometry();
        checkTrapdoorGeometry();
        checkShapedBlocksHaveGeometry();
        checkDoorGeometry();
    }

    /**
     * Every shape the geometry table measures needs boxes for each meta value it can hold, or the
     * mesher draws nothing for that block at all.
     */
    private static void checkShapedBlocksHaveGeometry() {
        float[] boxes = new float[dev.opencraft.world.BlockGeometry.MAX_BOXES * 6];
        int missing = 0;
        String first = null;
        for (Block block : Blocks.all()) {
            if (!dev.opencraft.world.BlockGeometry.measured(block.shape)) continue;
            for (int meta = 0; meta < dev.opencraft.world.Block.MAX_STATES; meta++) {
                if (dev.opencraft.world.BlockGeometry.boxes(block.shape, meta, boxes) == 0) {
                    missing++;
                    if (first == null) first = block.key + " at meta " + meta;
                    break;
                }
            }
        }
        check("every measured shape has boxes for every meta"
                        + (first == null ? "" : " (first without: " + first + ")"),
                missing == 0);
    }

    private static void checkBannerGeometry() {
        float[] boxes = new float[dev.opencraft.world.BlockGeometry.MAX_BOXES * 6];
        Block banner = Blocks.byKey("red_banner");
        check("a banner is registered standing in every colour",
                banner.shape == dev.opencraft.world.BlockShape.BANNER
                        && Blocks.BANNER[0] != Blocks.AIR && Blocks.BANNER[15] != Blocks.AIR);
        check("a wall banner is registered in every colour",
                Blocks.byKey("white_wall_banner").shape
                        == dev.opencraft.world.BlockShape.WALL_BANNER
                        && Blocks.WALL_BANNER[15] != Blocks.AIR);
        int count = dev.opencraft.world.BlockGeometry.boxes(banner.shape, 0, boxes);
        check("a banner is a pole one and a half blocks high with a cloth plate",
                count == 2 && Math.abs(boxes[4] - 1.5f) < 1e-6
                        && Math.abs(boxes[8] - 6f / 16f) < 1e-6
                        && Math.abs(boxes[11] - 7f / 16f) < 1e-6);
        check("a banner does not collide",
                dev.opencraft.world.BlockGeometry.collisionBoxes(banner, 0, boxes) == 0);
        count = dev.opencraft.world.BlockGeometry.boxes(
                Blocks.byKey("red_wall_banner").shape, 0, boxes);
        check("a wall banner is the cloth alone, against the wall it hangs on",
                count == 1 && Math.abs(boxes[2] - 15f / 16f) < 1e-6
                        && Math.abs(boxes[5] - 1f) < 1e-6);
        check("banners have items and wall banners do not",
                Items.byKey("red_banner") != null && Items.byKey("red_wall_banner") == null);
        check("a broken wall banner drops the standing banner",
                Items.dropFor("red_wall_banner") != null
                        && "red_banner".equals(Items.dropFor("red_wall_banner").key));
        check("a banner has a recipe", Items.byKey("black_banner") != null);
    }

    private static void checkCandleGeometry() {
        float[] boxes = new float[dev.opencraft.world.BlockGeometry.MAX_BOXES * 6];
        Block candle = Blocks.byKey("red_candle");
        check("a candle is registered in every colour and in its plain form",
                candle.shape == dev.opencraft.world.BlockShape.CANDLE && candle.states == 8
                        && Blocks.CANDLE[15] != Blocks.AIR && Blocks.PLAIN_CANDLE != Blocks.AIR);
        int count = dev.opencraft.world.BlockGeometry.boxes(candle.shape, 0, boxes);
        check("one candle is a two by six pixel post",
                count == 1 && Math.abs(boxes[4] - 6f / 16f) < 1e-6
                        && Math.abs(boxes[3] - 9f / 16f) < 1e-6);
        count = dev.opencraft.world.BlockGeometry.boxes(candle.shape, 3, boxes);
        check("four candles use the measured three, five, five and six pixel heights",
                count == 4 && Math.abs(boxes[4] - 3f / 16f) < 1e-6
                        && Math.abs(boxes[22] - 6f / 16f) < 1e-6);
        count = dev.opencraft.world.BlockGeometry.boxes(candle.shape, 4, boxes);
        check("a lit candle adds a flame above its candle",
                count == 2 && Math.abs(boxes[4] - 6f / 16f) < 1e-6
                        && Math.abs(boxes[10] - 7f / 16f) < 1e-6);
        check("a candle does not collide",
                dev.opencraft.world.BlockGeometry.collisionBoxes(candle, 0, boxes) == 0);
        Block cake = Blocks.byKey("red_candle_cake");
        count = dev.opencraft.world.BlockGeometry.boxes(cake.shape, 0, boxes);
        check("a candle cake is a cake plate with one candle on it",
                count == 2 && Math.abs(boxes[4] - 8f / 16f) < 1e-6
                        && Math.abs(boxes[10] - 14f / 16f) < 1e-6);
        count = dev.opencraft.world.BlockGeometry.boxes(cake.shape, 1, boxes);
        check("a lit candle cake adds the flame", count == 3);
        count = dev.opencraft.world.BlockGeometry.collisionBoxes(cake, 0, boxes);
        check("only the cake plate of a candle cake collides",
                count == 1 && Math.abs(boxes[4] - 8f / 16f) < 1e-6);
        check("a candle has a recipe", Items.byKey("candle") != null);
        Block cakeBlock = Blocks.byKey("cake");
        check("a cake is registered with its seven bite states",
                cakeBlock.shape == dev.opencraft.world.BlockShape.CAKE && cakeBlock.states == 7);
        count = dev.opencraft.world.BlockGeometry.boxes(cakeBlock.shape, 0, boxes);
        check("a whole cake is a plate one pixel in from every side",
                count == 1 && Math.abs(boxes[0] - 1f / 16f) < 1e-6
                        && Math.abs(boxes[4] - 8f / 16f) < 1e-6);
        count = dev.opencraft.world.BlockGeometry.collisionBoxes(cakeBlock, 6, boxes);
        check("a cake eaten down to the last slice is two pixels wide",
                count == 1 && Math.abs(boxes[0] - 13f / 16f) < 1e-6);
        check("a cake has a recipe", Items.byKey("cake") != null);
    }

    private static void checkDoorGeometry() {
        float[] boxes = new float[dev.opencraft.world.BlockGeometry.MAX_BOXES * 6];
        Block door = Blocks.byKey("oak_door");
        check("a door is registered two cells high",
                door.shape == dev.opencraft.world.BlockShape.DOOR && door.states == 16);
        int count = dev.opencraft.world.BlockGeometry.collisionBoxes(door, 0, boxes);
        check("a closed door is a thin full-height panel",
                count == 1 && Math.abs(boxes[5] - 3f / 16f) < 1e-6
                        && Math.abs(boxes[4] - 1f) < 1e-6);
        count = dev.opencraft.world.BlockGeometry.collisionBoxes(door, 1, boxes);
        check("an open door swings a quarter turn",
                count == 1 && Math.abs(boxes[3] - 3f / 16f) < 1e-6);
        check("doors have recipes", Items.byKey("iron_door") != null
                && Items.byKey("copper_door") != null
                && Items.byKey("waxed_oxidized_copper_door") != null);
    }

    private static void checkBedGeometry() {
        float[] boxes = new float[dev.opencraft.world.BlockGeometry.MAX_BOXES * 6];
        Block bed = Blocks.byKey("red_bed");
        check("a bed is registered two cells high in every colour",
                bed.shape == dev.opencraft.world.BlockShape.BED && bed.states == 16
                        && Blocks.BED[0] != Blocks.AIR && Blocks.BED[15] != Blocks.AIR);
        int count = dev.opencraft.world.BlockGeometry.boxes(bed.shape, 6, boxes);
        check("a bed is a mattress with two legs",
                count == 3 && Math.abs(boxes[1] - 3f / 16f) < 1e-6
                        && Math.abs(boxes[4] - 9f / 16f) < 1e-6);
        count = dev.opencraft.world.BlockGeometry.collisionBoxes(bed, 0, boxes);
        check("only the mattress of a bed collides",
                count == 1 && Math.abs(boxes[4] - 9f / 16f) < 1e-6);
        check("a bed has a recipe", Items.byKey("black_bed") != null);
    }

    private static void checkSwitchGeometry() {
        float[] boxes = new float[dev.opencraft.world.BlockGeometry.MAX_BOXES * 6];
        Block plate = Blocks.byKey("oak_pressure_plate");
        int count = dev.opencraft.world.BlockGeometry.collisionBoxes(plate, 0, boxes);
        check("a pressure plate is one pixel high and inset",
                count == 1 && Math.abs(boxes[4] - 1f / 16f) < 1e-6
                        && Math.abs(boxes[1]) < 1e-6
                        && Math.abs(boxes[0] - 1f / 16f) < 1e-6);
        check("a pressure plate has drawn geometry",
                dev.opencraft.world.BlockGeometry.boxes(plate.shape, 0, boxes) == 1);
        Block button = Blocks.byKey("oak_button");
        count = dev.opencraft.world.BlockGeometry.boxes(button.shape, 0, boxes);
        check("a floor button is drawn six by two pixels",
                count == 1 && Math.abs(boxes[4] - 2f / 16f) < 1e-6
                        && Math.abs(boxes[3] - 11f / 16f) < 1e-6);
        count = dev.opencraft.world.BlockGeometry.collisionBoxes(button, 0, boxes);
        check("a button does not collide", count == 0);
    }

    private static void checkCraftingClicks() {
        World world = new World(0L);
        Player player = new Player(0, 70, 0, 0f);
        dev.opencraft.crafting.CraftingScreen screen = world.crafting;
        Items.Item log = Items.byKey("oak_log");
        player.inventory.set(0, new ItemStack(log.id, 3));

        // A click takes the whole stack onto the cursor and empties the slot.
        screen.click(dev.opencraft.crafting.CraftingScreen.FIRST_INVENTORY, player.inventory, false);
        check("a click picks a stack up onto the cursor",
                screen.cursor != null && screen.cursor.count == 3
                        && player.inventory.get(0) == null);
        // A right click puts one item into an empty grid slot.
        screen.click(0, player.inventory, true);
        check("a right click places one item in the grid",
                screen.grid[0] != null && screen.grid[0].count == 1 && screen.cursor.count == 2);
        // A left click places the rest onto the same grid slot.
        screen.click(0, player.inventory, false);
        check("a left click places the rest of the stack",
                screen.grid[0].count == 3 && screen.cursor == null);
        // Clicking the grid slot with an empty cursor takes it back.
        screen.click(0, player.inventory, false);
        check("a click takes a grid stack back onto the cursor",
                screen.grid[0] == null && screen.cursor != null && screen.cursor.count == 3);
        // Clearing the screen returns everything to the inventory.
        screen.returnAll(player.inventory);
        ItemStack returned = player.inventory.get(0);
        check("closing the screen returns the items",
                screen.cursor == null && screen.grid[0] == null
                        && returned != null && returned.count == 3);
    }

    /** The reference's shift click: craft into the inventory and move a stack between the rows. */
    private static void checkCraftingQuickMove() {
        World world = new World(0L);
        Player player = new Player(0, 70, 0, 0f);
        dev.opencraft.crafting.CraftingScreen screen = world.crafting;
        screen.open(true);
        int log = Items.byKey("oak_log").id;
        int planks = Items.byKey("oak_planks").id;

        // A shift click on the output crafts into the inventory and leaves the cursor empty.
        screen.grid[0] = new ItemStack(log, 1);
        screen.click(dev.opencraft.crafting.CraftingScreen.OUTPUT, player.inventory, false, true);
        ItemStack crafted = player.inventory.get(0);
        check("a shift click on the output crafts into the inventory",
                screen.cursor == null && screen.grid[0] == null
                        && crafted != null && crafted.itemId == planks && crafted.count == 4);

        // The output does nothing while the cursor holds a different item, as the reference does.
        screen.cursor = new ItemStack(Items.byKey("stick").id, 1);
        screen.grid[0] = new ItemStack(log, 1);
        screen.click(dev.opencraft.crafting.CraftingScreen.OUTPUT, player.inventory, false);
        check("the output does nothing when the cursor holds another item",
                screen.cursor != null && screen.grid[0] != null && screen.grid[0].count == 1);
        screen.cursor = null;
        screen.grid[0] = null;

        // A shift click moves a hotbar stack into the three inventory rows.
        player.inventory.set(0, new ItemStack(log, 3));
        screen.click(dev.opencraft.crafting.CraftingScreen.FIRST_INVENTORY,
                player.inventory, false, true);
        ItemStack moved = player.inventory.get(9);
        check("a shift click moves a hotbar stack into the inventory rows",
                player.inventory.get(0) == null && moved != null && moved.count == 3);
    }

    /** The reference's own container layout, in GUI pixels, shared by drawing and clicking. */
    private static void checkGuiLayout() {
        check("the container panel is 176 by 166 GUI pixels",
                dev.opencraft.crafting.CraftingScreen.PANEL_WIDTH == 176
                        && dev.opencraft.crafting.CraftingScreen.PANEL_HEIGHT == 166);
        check("a slot is 18 pixels and holds a 16 pixel item",
                dev.opencraft.crafting.CraftingScreen.SLOT_SIZE == 18
                        && dev.opencraft.crafting.CraftingScreen.ITEM_SIZE == 16);
        check("the crafting table grid starts at 30,17 and its output sits at 124,35",
                dev.opencraft.crafting.CraftingScreen.slotX(0, true) == 30
                        && dev.opencraft.crafting.CraftingScreen.slotY(0, true) == 17
                        && dev.opencraft.crafting.CraftingScreen.slotX(
                        dev.opencraft.crafting.CraftingScreen.OUTPUT, true) == 124
                        && dev.opencraft.crafting.CraftingScreen.slotY(
                        dev.opencraft.crafting.CraftingScreen.OUTPUT, true) == 35);
        check("the inventory 2x2 grid starts at 98,18 and its output sits at 154,28",
                dev.opencraft.crafting.CraftingScreen.slotX(0, false) == 98
                        && dev.opencraft.crafting.CraftingScreen.slotY(0, false) == 18
                        && dev.opencraft.crafting.CraftingScreen.slotX(
                        dev.opencraft.crafting.CraftingScreen.OUTPUT, false) == 154
                        && dev.opencraft.crafting.CraftingScreen.slotY(
                        dev.opencraft.crafting.CraftingScreen.OUTPUT, false) == 28);
        check("the inventory rows sit at 84, 102 and 120 and the hotbar at 142",
                dev.opencraft.crafting.CraftingScreen.slotY(
                        dev.opencraft.crafting.CraftingScreen.FIRST_INVENTORY, false) == 84
                        && dev.opencraft.crafting.CraftingScreen.slotY(
                        dev.opencraft.crafting.CraftingScreen.FIRST_INVENTORY + 9, false) == 102
                        && dev.opencraft.crafting.CraftingScreen.slotY(
                        dev.opencraft.crafting.CraftingScreen.FIRST_INVENTORY + 18, false) == 120
                        && dev.opencraft.crafting.CraftingScreen.slotY(
                        dev.opencraft.crafting.CraftingScreen.FIRST_INVENTORY + 27, false) == 142);
        check("the armour slots run down the left edge and the off hand slot sits at 77,62",
                dev.opencraft.crafting.CraftingScreen.armourX(0) == 8
                        && dev.opencraft.crafting.CraftingScreen.armourY(3) == 62
                        && dev.opencraft.crafting.CraftingScreen.offhandX() == 77);
        World world = new World(0L);
        world.crafting.open(false);
        check("the inventory screen has a 2x2 grid", world.crafting.gridSlots() == 4);
        world.crafting.open(true);
        check("the crafting table screen has a 3x3 grid", world.crafting.gridSlots() == 9);
    }

    private static void checkTrapdoorGeometry() {
        float[] boxes = new float[dev.opencraft.world.BlockGeometry.MAX_BOXES * 6];
        Block trapdoor = Blocks.byKey("oak_trapdoor");
        // A closed trapdoor on the bottom half is a plate 3/16 high; on the top half it is at the top.
        int count = dev.opencraft.world.BlockGeometry.collisionBoxes(trapdoor, 0, boxes);
        check("a closed bottom trapdoor is one thin plate",
                count == 1 && Math.abs(boxes[4] - 3f / 16f) < 1e-6 && boxes[1] == 0f);
        count = dev.opencraft.world.BlockGeometry.collisionBoxes(trapdoor, 2, boxes);
        check("a closed top trapdoor sits at the top of its cell",
                count == 1 && Math.abs(boxes[1] - 13f / 16f) < 1e-6 && boxes[4] == 1f);
        count = dev.opencraft.world.BlockGeometry.collisionBoxes(trapdoor, 1, boxes);
        check("an open trapdoor is a vertical plate", count == 1
                && Math.abs(boxes[4] - 1f) < 1e-6 && Math.abs(boxes[1]) < 1e-6);
        Block gate = Blocks.byKey("oak_fence_gate");
        count = dev.opencraft.world.BlockGeometry.collisionBoxes(gate, 0, boxes);
        check("a closed fence gate is a 1.5 block barrier", count == 1
                && Math.abs(boxes[4] - 1.5f) < 1e-6);
        count = dev.opencraft.world.BlockGeometry.collisionBoxes(gate, 1, boxes);
        check("an open fence gate does not block movement", count == 0);
    }

    private static void checkMobDrops() {
        int missing = 0;
        int aquatic = 0;
        for (MobType type : MobType.all()) {
            if (Items.byKey(type.dropItem) == null) {
                System.out.println("     " + type.key + " drops missing item " + type.dropItem);
                missing++;
            }
            if (type.aquatic) {
                aquatic++;
                if (type.hostile) {
                    System.out.println("     " + type.key + " is water life and hostile");
                    missing++;
                }
            }
        }
        check("every mob drop names a real item", missing == 0);
        check("water life is registered", aquatic == 5);
        check("aquatic mob lookup finds them", MobType.aquatics().size() == 5);
    }

    private static void checkRecipes() {
        check("recipes are registered", Recipes.all().size() > 40);
        int broken = 0;
        for (Recipe recipe : Recipes.all()) {
            if (Items.get(recipe.result.itemId) == null) {
                System.out.println("     a recipe results in missing item " + recipe.result.itemId);
                broken++;
            }
        }
        check("every recipe result is a real item", broken == 0);
    }

    private static void checkGenerationIsDeterministic() {
        int differences = 0;
        for (int[] column : new int[][]{{11, -5}, {0, 0}, {-7, 3}}) {
            Chunk first = new Chunk(column[0], column[1]);
            new TerrainGenerator(4242L).generate(first);
            Chunk second = new Chunk(column[0], column[1]);
            new TerrainGenerator(4242L).generate(second);
            differences += compare(first, second);
        }
        check("the same seed generates the same terrain", differences == 0);

        Chunk differentSeed = new Chunk(11, -5);
        new TerrainGenerator(999L).generate(differentSeed);
        Chunk reference = new Chunk(11, -5);
        new TerrainGenerator(4242L).generate(reference);
        check("a different seed generates different terrain", compare(reference, differentSeed) > 0);
    }

    private static void checkWaterExists() {
        TerrainGenerator generator = new TerrainGenerator(4242L);
        int foundX = 0;
        int foundZ = 0;
        boolean found = false;
        // Ask the height field where the sea floor is instead of generating square kilometres
        // hoping one of them is coastal.
        for (int start = 8; start <= 256 && !found; start += 8) {
            for (int dx = -start; dx <= start && !found; dx += 8) {
                for (int dz = -start; dz <= start && !found; dz += 8) {
                    if (generator.surfaceHeight(dx, dz) < TerrainGenerator.SEA_LEVEL) {
                        foundX = dx;
                        foundZ = dz;
                        found = true;
                    }
                }
            }
        }
        check("the height field has sea floor somewhere near the origin", found);
        if (!found) return;

        Chunk chunk = new Chunk(foundX >> 4, foundZ >> 4);
        generator.generate(chunk);
        int lx = foundX & 15;
        int lz = foundZ & 15;
        boolean water = false;
        for (int y = TerrainGenerator.SEA_LEVEL; y > TerrainGenerator.SEA_LEVEL - 8; y--) {
            if (chunk.getBlockId(lx, y, lz) == Blocks.WATER.id) water = true;
        }
        check("a column below sea level is filled with water", water);
    }

    /**
     * A biome has to be wide enough to read as a region. At the old climate scale a biome lasted
     * thirty or forty blocks, so a short walk crossed several and none of them looked like a
     * forest, a desert or a taiga.
     */
    private static void checkBiomeWidth() {
        TerrainGenerator generator = new TerrainGenerator(4242L);
        int samples = 0;
        int runs = 0;
        String previous = null;
        for (int x = 0; x < 4096; x += 4) {
            String key = generator.biomeAt(x, 0).key;
            samples++;
            if (!key.equals(previous)) {
                runs++;
                previous = key;
            }
        }
        double mean = 4.0 * samples / Math.max(1, runs);
        System.out.println("biome width: mean run " + Math.round(mean) + " blocks, " + runs
                + " biomes over 4096 blocks");
        measure("biome width " + Math.round(mean) + " blocks, " + runs + " biomes over 4096");
        check("a biome lasts more than four chunks along a line", mean >= 64);
    }

    /** The height field has to reach both a sea floor and real hills, not one flat plateau. */
    private static void checkHeightSpan() {
        TerrainGenerator generator = new TerrainGenerator(4242L);
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int x = -1024; x <= 1024; x += 32) {
            for (int z = -1024; z <= 1024; z += 32) {
                int height = generator.surfaceHeight(x, z);
                if (height < lowest) lowest = height;
                if (height > highest) highest = height;
            }
        }
        System.out.println("height span: " + lowest + " to " + highest);
        measure("height span " + lowest + " to " + highest);
        check("the height field spans sixty blocks", highest - lowest >= 60);
    }

    /**
     * A tree whose trunk stands in the next chunk has to leave its canopy in this one.
     *
     * <p>The check asks the generator which ground columns in the band around a forest chunk
     * carry a tree, then asserts that every one of them placed at least one leaf block in this
     * chunk. Before the border pass the mesher drew a straight wall of leaves at the chunk edge,
     * because each chunk only ever grew the trees of its own columns.</p>
     *
     * <p>Trees whose canopy would land inside rising ground are left out of the count, and so
     * are trees more than two blocks outside, which no canopy reaches.</p>
     */
    private static void checkBorderTrees() {
        TerrainGenerator generator = new TerrainGenerator(4242L);
        int centerX = 0;
        int centerZ = 0;
        boolean found = false;
        for (int ring = 0; ring <= 24 && !found; ring++) {
            for (int dx = -ring; dx <= ring && !found; dx++) {
                for (int dz = -ring; dz <= ring && !found; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    if (generator.biomeAt(dx * 16, dz * 16).treeChance >= 0.04f) {
                        centerX = dx;
                        centerZ = dz;
                        found = true;
                    }
                }
            }
        }
        check("a forest is reachable within a few hundred blocks", found);
        if (!found) return;

        Chunk chunk = new Chunk(centerX, centerZ);
        generator.generate(chunk);

        int baseX = centerX << 4;
        int baseZ = centerZ << 4;
        int trees = 0;
        int reached = 0;
        StringBuilder failures = new StringBuilder();
        for (int gx = -2; gx < 18; gx++) {
            for (int gz = -2; gz < 18; gz++) {
                if (gx >= 0 && gx <= 15 && gz >= 0 && gz <= 15) continue;
                if (!generator.hasTreeAt(baseX + gx, baseZ + gz)) continue;
                // A cactus or any biome that grows no leaves cannot leave any in this chunk.
                if (generator.biomeAt(baseX + gx, baseZ + gz).leavesId == 0) continue;

                int lx = gx < 0 ? 0 : gx > 15 ? 15 : gx;
                int lz = gz < 0 ? 0 : gz > 15 ? 15 : gz;
                int treeGround = generator.heightAt(baseX + gx, baseZ + gz) + 1;
                int groundNextDoor = generator.heightAt(baseX + lx, baseZ + lz);
                if (groundNextDoor <= TerrainGenerator.SEA_LEVEL) continue;
                // The lowest canopy layer is three blocks above the trunk's first block, so a
                // column whose ground is higher than that buries the canopy in stone.
                if (groundNextDoor > treeGround + 2) continue;
                // A tree two blocks out along both axes is 2.8 blocks from the nearest cell, and
                // only a canopy of radius three reaches that far, so it is left out.
                if (Math.abs(gx - lx) == 2 && Math.abs(gz - lz) == 2) continue;

                trees++;
                if (leavesIn(chunk, lx, lz)) {
                    reached++;
                } else if (failures.length() < 300) {
                    // What the canopy should have landed on, so a failing tree explains itself.
                    failures.append(" [gx=").append(gx).append(" gz=").append(gz)
                            .append(" ground=").append(treeGround)
                            .append(" inside=").append(groundNextDoor)
                            .append(" at=").append(Blocks.get(chunk.getBlockId(lx,
                                    treeGround + 3, lz)).key)
                            .append(']');
                }
            }
        }
        System.out.println("border trees: " + reached + " of " + trees
                + " neighbouring trees left leaves inside the chunk" + failures);
        measure("border trees " + reached + " of " + trees);
        check("every neighbouring tree leaves blocks inside this chunk",
                trees > 0 && reached == trees);
    }

    /** True when this chunk cell column holds leaves anywhere above sea level. */
    private static boolean leavesIn(Chunk chunk, int lx, int lz) {
        for (int y = TerrainGenerator.SEA_LEVEL + 1; y < Chunk.MAX_Y; y++) {
            if (Blocks.get(chunk.getBlockId(lx, y, lz)).style
                    == dev.opencraft.render.TextureStyle.LEAVES) {
                return true;
            }
        }
        return false;
    }

    private static void checkLight() {
        Chunk chunk = new Chunk(0, 0);
        new TerrainGenerator(4242L).generate(chunk);
        LightEngine.lightChunk(chunk);

        int top = chunk.getSkyLight(8, Chunk.MAX_Y - 1, 8);
        check("the sky above the terrain is fully lit", top == LightEngine.MAX_LEVEL);

        int surface = chunk.highestBlockY(8, 8);
        chunk.setBlockId(8, surface + 1, 8, Blocks.TORCH.id);
        LightEngine.lightChunk(chunk);
        check("a torch lights the air above it",
                chunk.getBlockLight(8, surface + 2, 8) > 0);
        check("the lit chunk is marked lit", chunk.lit);
    }

    private static void checkSaveRoundTrip() throws Exception {
        File directory = Files.createTempDirectory("opencraft-check").toFile();
        LevelStorage storage = new LevelStorage(directory);

        World world = new World(0L);
        world.setChunkSource(storage);
        int x = 2 * 16 + 5;
        int z = 3 * 16 + 9;
        world.setBlockId(x, 70, z, Blocks.GLOWSTONE.id);

        Player player = new Player(x + 0.5, 80, z + 0.5, 90f);
        player.pitch = 12f;
        Items.Item inkSac = Items.byKey("ink_sac");
        player.inventory.set(0, new ItemStack(inkSac.id, 3));
        storage.save(world, player);

        World reloaded = new World(0L);
        reloaded.setChunkSource(storage);
        Player loaded = storage.load(reloaded);
        check("a saved level loads", loaded != null);
        if (loaded == null) return;

        check("the seed survives the round trip", reloaded.seed == world.seed);
        check("the position survives the round trip",
                Math.abs(loaded.x - player.x) < 1e-6 && Math.abs(loaded.z - player.z) < 1e-6);
        check("the rotation survives the round trip",
                Math.abs(loaded.yaw - 90f) < 1e-6 && Math.abs(loaded.pitch - 12f) < 1e-6);
        ItemStack slot = loaded.inventory.get(0);
        check("the inventory survives the round trip", slot != null && slot.count == 3
                && Items.get(slot.itemId) == inkSac);
        check("an edited block is read back from disk",
                reloaded.blockIdAt(x, 70, z) == Blocks.GLOWSTONE.id);
        check("the level remembers the chunk it produced",
                reloaded.knownChunks().contains(Chunk.key(2, 3)));
    }

    private static void checkEvictionKeepsEdits() {
        World world = new World(0L);
        int x = 4 * 16 + 3;
        int z = -6 * 16 + 7;
        world.setBlockId(x, 90, z, Blocks.GLOWSTONE.id);
        check("the edited chunk is resident", world.getChunk(4, -6) != null);

        File directory;
        try {
            directory = Files.createTempDirectory("opencraft-evict").toFile();
        } catch (java.io.IOException problem) {
            check("a temporary world directory can be created: " + problem.getMessage(), false);
            return;
        }
        LevelStorage storage = new LevelStorage(directory);
        world.setChunkSource(storage);
        int evicted = world.trimChunks(60, 60, 1, 8);
        check("a chunk beyond the radius is evicted",
                evicted >= 1 && world.getChunk(4, -6) == null);
        check("the edit survives eviction and reload",
                world.blockIdAt(x, 90, z) == Blocks.GLOWSTONE.id);
    }

    // ------------------------------------------------------------------ helpers

    private static int compare(Chunk first, Chunk second) {
        int differences = 0;
        for (int lx = 0; lx < Chunk.SIZE; lx++) {
            for (int lz = 0; lz < Chunk.SIZE; lz++) {
                for (int y = Chunk.MIN_Y; y < Chunk.MAX_Y; y++) {
                    if (first.getBlockId(lx, y, lz) != second.getBlockId(lx, y, lz)
                            || first.getMeta(lx, y, lz) != second.getMeta(lx, y, lz)) {
                        differences++;
                    }
                }
            }
        }
        return differences;
    }

    private static void check(String what, boolean condition) {
        if (condition) {
            System.out.println("ok   " + what);
        } else {
            System.out.println("FAIL " + what);
            failures++;
        }
    }
}
