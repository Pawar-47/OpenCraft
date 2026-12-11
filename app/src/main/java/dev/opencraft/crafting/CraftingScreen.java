package dev.opencraft.crafting;

import dev.opencraft.item.Inventory;
import dev.opencraft.item.ItemStack;

/**
 * The two container screens of the reference, drawn and clicked from one layout table.
 *
 * <p>The metrics are the reference's own, in GUI pixels: a 176 by 166 panel, an 18 by 18 slot with a
 * 16 by 16 item in it, a 2x2 grid at (98,18) with its output at (154,28) for the inventory screen,
 * and a 3x3 grid at (30,17) with its output at (124,35) for the crafting table. Both screens carry
 * the three inventory rows at y 84, 102 and 120 and the hotbar at y 142; the inventory screen also
 * has four armour slots down its left edge and an off hand slot.</p>
 *
 * <p>Interaction follows the reference: a click picks a stack up onto a cursor, the next click
 * places it again, a right click takes or places half, and the output slot crafts once per click.
 * The layout is shared with the renderer so a click and a drawn slot cannot disagree.</p>
 */
public final class CraftingScreen {

    /** Returned by {@link #hitTest} when the point is not on any slot. */
    public static final int NONE = -1;
    /** The output slot. */
    public static final int OUTPUT = 9;
    /** Inventory slots are {@code FIRST_INVENTORY + i}, i in 0..35: three rows then the hotbar. */
    public static final int FIRST_INVENTORY = 10;
    public static final int INVENTORY_SLOTS = 36;

    /** The reference container panel, in GUI pixels. */
    public static final int PANEL_WIDTH = 176;
    public static final int PANEL_HEIGHT = 166;
    /** A slot is 18 by 18 GUI pixels and holds a 16 by 16 item. */
    public static final int SLOT_SIZE = 18;
    public static final int ITEM_SIZE = 16;
    /**
     * One GUI pixel as a fraction of the half height of the screen: the panel takes 92 percent of
     * the screen height, so the reference layout keeps its proportions at any size.
     */
    public static final float UNIT = 0.49f / (PANEL_HEIGHT / 2f);

    /** The 3x3 grid and its output, as top left corners in GUI pixels. */
    private static final int[][] TABLE_GRID = {
            {30, 17}, {48, 17}, {66, 17},
            {30, 35}, {48, 35}, {66, 35},
            {30, 53}, {48, 53}, {66, 53}
    };
    private static final int TABLE_OUTPUT_X = 124;
    private static final int TABLE_OUTPUT_Y = 35;
    /** The 2x2 grid and its output on the inventory screen. */
    private static final int[][] INVENTORY_GRID = {{98, 18}, {116, 18}, {98, 36}, {116, 36}};
    private static final int INVENTORY_OUTPUT_X = 154;
    private static final int INVENTORY_OUTPUT_Y = 28;
    /** The four armour slots and the off hand slot of the inventory screen. */
    private static final int[][] ARMOUR = {{8, 8}, {8, 26}, {8, 44}, {8, 62}};
    private static final int OFFHAND_X = 77;
    private static final int OFFHAND_Y = 62;
    /** The player model area of the inventory screen, which the reference fills with the player. */
    public static final int PLAYER_X = 26;
    public static final int PLAYER_Y = 8;
    public static final int PLAYER_SIZE = 50;

    public final ItemStack[] grid = new ItemStack[9];
    /** The stack held on the cursor, as the reference holds one while the screen is open. */
    public ItemStack cursor;
    /** Where the cursor stack is drawn, updated by the last click so it follows the finger. */
    public float cursorX = -0.22f;
    public float cursorY;
    public boolean open;
    /** True for the crafting table's 3x3 grid, false for the inventory's 2x2 grid. */
    public boolean table;

    /** Opens the inventory screen, or the crafting table screen when a table is used. */
    public void open(boolean table) {
        this.open = true;
        this.table = table;
    }

    /** Closes the screen, returning the cursor and the ingredients to the inventory. */
    public void close(Inventory inventory) {
        returnAll(inventory);
        open = false;
    }

    /** The stack the current grid would craft, shown in the output slot. */
    public ItemStack preview() {
        return Recipes.craft(grid);
    }

    /** How many grid slots the open screen has: nine on a table, four in the inventory. */
    public int gridSlots() {
        return table ? 9 : 4;
    }

    /** The grid cell behind a visible 2x2 slot, so a compact grid still matches recipes. */
    private int gridIndex(int slot) {
        if (table) return slot;
        return (slot / 2) * 3 + slot % 2;
    }

    /**
     * One click on a slot.
     *
     * @param right true for the half-stack click
     */
    public void click(int index, Inventory inventory, boolean right) {
        click(index, inventory, right, false);
    }

    /**
     * One click on a slot, with the reference's shift click as {@code shift}: a shift click on the
     * output crafts as many as the inventory holds, one on a grid slot empties that slot into the
     * inventory, and one on a hotbar or inventory slot moves the stack to the other of the two.
     */
    public void click(int index, Inventory inventory, boolean right, boolean shift) {
        if (index == NONE) return;
        if (shift) {
            quickMove(index, inventory);
            return;
        }
        if (index == OUTPUT) {
            craftOutput(inventory);
            return;
        }
        boolean inGrid = index < OUTPUT && index < gridSlots();
        int slot = inGrid ? gridIndex(index) : index - FIRST_INVENTORY;
        ItemStack stack = inGrid ? grid[slot] : inventory.get(slot);
        if (cursor == null) {
            if (stack == null) return;
            int take = right ? (stack.count + 1) / 2 : stack.count;
            cursor = copyOf(stack, take);
            stack.count -= take;
            if (stack.count <= 0) set(inventory, slot, inGrid, null);
            return;
        }
        if (stack == null) {
            int place = right ? 1 : cursor.count;
            set(inventory, slot, inGrid, copyOf(cursor, place));
            cursor.count -= place;
            if (cursor.count <= 0) cursor = null;
            return;
        }
        if (stack.itemId != cursor.itemId) return;
        int room = stack.maxStack() - stack.count;
        if (room <= 0) return;
        int place = Math.min(room, right ? 1 : cursor.count);
        stack.count += place;
        cursor.count -= place;
        if (cursor.count <= 0) cursor = null;
    }

    /**
     * The shift click. The reference never leaves a stack half moved: a grid slot goes back to the
     * inventory, a hotbar stack to the inventory rows, an inventory stack to the hotbar, and the
     * output crafts into the inventory until the recipe no longer matches or it is full.
     */
    private void quickMove(int index, Inventory inventory) {
        if (index == OUTPUT) {
            craftAll(inventory);
            return;
        }
        if (index < OUTPUT) {
            if (index >= gridSlots()) return;
            int slot = gridIndex(index);
            if (grid[slot] != null) {
                inventory.add(grid[slot]);
                grid[slot] = null;
            }
            return;
        }
        int slot = index - FIRST_INVENTORY;
        ItemStack stack = inventory.get(slot);
        if (stack == null) return;
        // Slots 0..8 are the hotbar and 9..35 the three rows above it: move into the other of
        // the two, merging into matching stacks first and then filling empty slots.
        int from = slot < 9 ? 9 : 0;
        int to = slot < 9 ? INVENTORY_SLOTS : 9;
        for (int i = from; i < to && stack.count > 0; i++) {
            ItemStack target = inventory.get(i);
            if (target == null || target.itemId != stack.itemId || target.damage != stack.damage) {
                continue;
            }
            int room = target.maxStack() - target.count;
            if (room <= 0) continue;
            int moved = Math.min(room, stack.count);
            target.count += moved;
            stack.count -= moved;
        }
        for (int i = from; i < to && stack.count > 0; i++) {
            if (inventory.get(i) != null) continue;
            inventory.set(i, copyOf(stack, stack.count));
            stack.count = 0;
        }
        if (stack.count <= 0) inventory.set(slot, null);
    }

    /** Crafts as many as the inventory has room for, as the reference's shift click does. */
    public void craftAll(Inventory inventory) {
        for (int guard = 0; guard < 64; guard++) {
            ItemStack result = Recipes.craft(grid);
            if (result == null) return;
            if (!inventory.add(result)) return;
            consumeIngredients();
        }
    }

    /** Takes one of each ingredient, clearing the slot when it runs out. */
    private void consumeIngredients() {
        for (int i = 0; i < grid.length; i++) {
            ItemStack stack = grid[i];
            if (stack == null) continue;
            stack.count--;
            if (stack.count <= 0) grid[i] = null;
        }
    }

    /**
     * Takes the crafted stack onto the cursor. As in the reference, nothing happens when the cursor
     * already holds a different item or the two stacks do not fit together; the shift click is what
     * crafts into the inventory.
     */
    public void craftOutput(Inventory inventory) {
        ItemStack result = Recipes.craft(grid);
        if (result == null) return;
        if (cursor == null) {
            cursor = result;
        } else if (cursor.itemId == result.itemId
                && cursor.count + result.count <= cursor.maxStack()) {
            cursor.count += result.count;
        } else {
            return;
        }
        consumeIngredients();
    }

    /** Returns the cursor and every ingredient to the inventory, as closing the screen does. */
    public void returnAll(Inventory inventory) {
        if (cursor != null) {
            inventory.add(cursor);
            cursor = null;
        }
        for (int i = 0; i < grid.length; i++) {
            if (grid[i] != null) {
                inventory.add(grid[i]);
                grid[i] = null;
            }
        }
    }

    private void set(Inventory inventory, int slot, boolean inGrid, ItemStack stack) {
        if (inGrid) {
            grid[slot] = stack;
        } else {
            inventory.set(slot, stack);
        }
    }

    private static ItemStack copyOf(ItemStack stack, int count) {
        ItemStack copy = new ItemStack(stack.itemId, count);
        copy.damage = stack.damage;
        return copy;
    }

    // ------------------------------------------------------------------ layout

    /** The left edge of a slot in GUI pixels, counted from the panel's top left corner. */
    public static int slotX(int index, boolean table) {
        if (index == OUTPUT) {
            return table ? TABLE_OUTPUT_X : INVENTORY_OUTPUT_X;
        }
        if (index < OUTPUT) {
            return table ? TABLE_GRID[index][0] : INVENTORY_GRID[index][0];
        }
        return 8 + SLOT_SIZE * ((index - FIRST_INVENTORY) % 9);
    }

    /** The top edge of a slot in GUI pixels, counted from the panel's top left corner. */
    public static int slotY(int index, boolean table) {
        if (index == OUTPUT) {
            return table ? TABLE_OUTPUT_Y : INVENTORY_OUTPUT_Y;
        }
        if (index < OUTPUT) {
            return table ? TABLE_GRID[index][1] : INVENTORY_GRID[index][1];
        }
        // Three inventory rows at 84, 102 and 120, then a four pixel gap and the hotbar at 142.
        int row = (index - FIRST_INVENTORY) / 9;
        return row < 3 ? 84 + SLOT_SIZE * row : 142;
    }

    /** The armour slot's left edge, in GUI pixels, for slot 0..3. */
    public static int armourX(int slot) {
        return ARMOUR[slot][0];
    }

    public static int armourY(int slot) {
        return ARMOUR[slot][1];
    }

    public static int offhandX() {
        return OFFHAND_X;
    }

    public static int offhandY() {
        return OFFHAND_Y;
    }

    /** Screen x of a GUI pixel column counted from the panel's left edge. */
    public float screenX(float guiX, float aspect) {
        return (guiX - PANEL_WIDTH / 2f) * UNIT / aspect;
    }

    /** Screen y of a GUI pixel row counted from the panel's top edge. */
    public float screenY(float guiY) {
        return (PANEL_HEIGHT / 2f - guiY) * UNIT;
    }

    public float panelHalfWidth(float aspect) {
        return (PANEL_WIDTH / 2f) * UNIT / aspect;
    }

    public float panelHalfHeight() {
        return (PANEL_HEIGHT / 2f) * UNIT;
    }

    /** Half a slot in screen units, so a slot is 18 GUI pixels square. */
    public float slotHalfWidth(float aspect) {
        return (SLOT_SIZE / 2f) * UNIT / aspect;
    }

    public float slotHalfHeight() {
        return (SLOT_SIZE / 2f) * UNIT;
    }

    /** Half an item in screen units, so an item is 16 GUI pixels square inside its slot. */
    public static float itemHalfWidth(float aspect) {
        return (ITEM_SIZE / 2f) * UNIT / aspect;
    }

    public static float itemHalfHeight() {
        return (ITEM_SIZE / 2f) * UNIT;
    }

    /** One GUI pixel in screen units, for the panel bevels and the slot frames. */
    public static float pixelWidth(float aspect) {
        return UNIT / aspect;
    }

    public static float pixelHeight() {
        return UNIT;
    }

    /** @return the slot index under a normalised device coordinate, or {@link #NONE} */
    public int hitTest(float x, float y, float aspect) {
        float guiX = x * aspect / UNIT + PANEL_WIDTH / 2f;
        float guiY = PANEL_HEIGHT / 2f - y / UNIT;
        if (guiX < 0f || guiX >= PANEL_WIDTH || guiY < 0f || guiY >= PANEL_HEIGHT) {
            return NONE;
        }
        int last = FIRST_INVENTORY + INVENTORY_SLOTS;
        for (int index = 0; index < last; index++) {
            if (index < OUTPUT && index >= gridSlots()) continue;
            float left = slotX(index, table);
            float top = slotY(index, table);
            if (guiX >= left && guiX < left + SLOT_SIZE
                    && guiY >= top && guiY < top + SLOT_SIZE) {
                return index;
            }
        }
        return NONE;
    }
}
