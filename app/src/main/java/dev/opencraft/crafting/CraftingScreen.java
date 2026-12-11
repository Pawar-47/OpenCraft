package dev.opencraft.crafting;

import dev.opencraft.item.Inventory;
import dev.opencraft.item.ItemStack;

/**
 * The crafting screen: a 3x3 grid, an output slot and the player's 36 inventory slots.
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

    /** Half size of a slot in normalised device coordinates (height). */
    public static final float SLOT = 0.049f;

    public final ItemStack[] grid = new ItemStack[9];
    /** The stack held on the cursor, as the reference holds one while the screen is open. */
    public ItemStack cursor;
    /** Where the cursor stack is drawn, updated by the last click so it follows the finger. */
    public float cursorX = -0.22f;
    public float cursorY;
    public boolean open;

    public void toggle() {
        open = !open;
    }

    /** The stack the current grid would craft, shown in the output slot. */
    public ItemStack preview() {
        return Recipes.craft(grid);
    }

    /**
     * One click on a slot.
     *
     * @param right true for the half-stack click
     */
    public void click(int index, Inventory inventory, boolean right) {
        if (index == NONE) return;
        if (index == OUTPUT) {
            craftOutput(inventory);
            return;
        }
        boolean inGrid = index < 9;
        ItemStack stack = inGrid ? grid[index] : inventory.get(index - FIRST_INVENTORY);
        if (cursor == null) {
            if (stack == null) return;
            int take = right ? (stack.count + 1) / 2 : stack.count;
            cursor = copyOf(stack, take);
            stack.count -= take;
            if (stack.count <= 0) set(inventory, index, inGrid, null);
            return;
        }
        if (stack == null) {
            int place = right ? 1 : cursor.count;
            set(inventory, index, inGrid, copyOf(cursor, place));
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

    /** Takes the crafted stack onto the cursor, or into the inventory when the cursor is full. */
    public void craftOutput(Inventory inventory) {
        ItemStack result = Recipes.craft(grid);
        if (result == null) return;
        if (cursor == null) {
            cursor = result;
        } else if (cursor.itemId == result.itemId && cursor.count + result.count <= cursor.maxStack()) {
            cursor.count += result.count;
        } else {
            if (!inventory.add(result)) return;
        }
        for (int i = 0; i < grid.length; i++) {
            ItemStack stack = grid[i];
            if (stack == null) continue;
            stack.count--;
            if (stack.count <= 0) grid[i] = null;
        }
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

    private void set(Inventory inventory, int index, boolean inGrid, ItemStack stack) {
        if (inGrid) {
            grid[index] = stack;
        } else {
            inventory.set(index - FIRST_INVENTORY, stack);
        }
    }

    private static ItemStack copyOf(ItemStack stack, int count) {
        ItemStack copy = new ItemStack(stack.itemId, count);
        copy.damage = stack.damage;
        return copy;
    }

    // ------------------------------------------------------------------ layout

    /** A 3x3 grid on the left, the output to its right, then three inventory rows and the hotbar. */
    public static float slotCenterX(int index, float aspect) {
        if (index < 9) {
            return -0.52f + (index % 3) * 0.075f;
        }
        if (index == OUTPUT) {
            return -0.22f;
        }
        int slot = index - FIRST_INVENTORY;
        return -0.62f + (slot % 9) * 0.072f;
    }

    public static float slotCenterY(int index) {
        if (index < 9) {
            return 0.40f - (index / 3) * 0.075f;
        }
        if (index == OUTPUT) {
            return 0.325f;
        }
        int slot = index - FIRST_INVENTORY;
        return 0.05f - (slot / 9) * 0.12f;
    }

    public static float halfWidth(float aspect) {
        return SLOT / aspect;
    }

    public static float halfHeight() {
        return SLOT;
    }

    /** @return the slot index under a normalised device coordinate, or {@link #NONE} */
    public static int hitTest(float x, float y, float aspect) {
        float halfX = halfWidth(aspect);
        float halfY = halfHeight();
        for (int index = 0; index < FIRST_INVENTORY + INVENTORY_SLOTS; index++) {
            if (Math.abs(x - slotCenterX(index, aspect)) <= halfX
                    && Math.abs(y - slotCenterY(index)) <= halfY) {
                return index;
            }
        }
        return NONE;
    }
}
