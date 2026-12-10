package dev.opencraft.crafting;

import dev.opencraft.item.Inventory;
import dev.opencraft.item.ItemStack;

/**
 * The crafting screen: a 3x3 grid, an output slot and the player's main inventory.
 *
 * <p>Interaction is tap based: tap an inventory slot to put one item into the grid, tap a grid
 * slot to take one back, tap the output to craft. The layout is shared with the renderer so a
 * tap and a drawn slot cannot disagree.</p>
 */
public final class CraftingScreen {

    /** Returned by {@link #hitTest} when the point is not on any slot. */
    public static final int NONE = -1;
    /** The output slot. */
    public static final int OUTPUT = 9;
    /** Inventory slots are {@code FIRST_INVENTORY + i}, i in 0..26. */
    public static final int FIRST_INVENTORY = 10;
    public static final int INVENTORY_SLOTS = 27;

    /** Half size of a slot in normalised device coordinates (height). */
    public static final float SLOT = 0.055f;

    public final ItemStack[] grid = new ItemStack[9];
    public boolean open;

    public void toggle() {
        open = !open;
    }

    /** The stack the current grid would craft, shown in the output slot. */
    public ItemStack preview() {
        return Recipes.craft(grid);
    }

    /** Takes one item out of a grid slot and back into the inventory. */
    public void takeFromGrid(Inventory inventory, int index) {
        if (index < 0 || index >= grid.length) return;
        ItemStack stack = grid[index];
        if (stack == null) return;
        ItemStack single = new ItemStack(stack.itemId, 1);
        single.damage = stack.damage;
        inventory.add(single);
        stack.count--;
        if (stack.count <= 0) grid[index] = null;
    }

    /** Moves one item from an inventory slot into the first free grid slot. */
    public void putIntoGrid(Inventory inventory, int slot) {
        ItemStack single = inventory.removeOne(slot);
        if (single == null) return;
        for (int i = 0; i < grid.length; i++) {
            ItemStack existing = grid[i];
            if (existing == null) {
                grid[i] = single;
                return;
            }
            if (existing.sameItem(single) && existing.count < existing.maxStack()) {
                existing.count++;
                return;
            }
        }
        inventory.add(single);
    }

    /** Consumes one of each ingredient and adds the result to the inventory. */
    public ItemStack craft(Inventory inventory) {
        ItemStack result = Recipes.craft(grid);
        if (result == null) return null;
        for (int i = 0; i < grid.length; i++) {
            ItemStack stack = grid[i];
            if (stack == null) continue;
            stack.count--;
            if (stack.count <= 0) grid[i] = null;
        }
        inventory.add(result);
        return result;
    }

    /** Returns every ingredient when the screen is closed. */
    public void returnAll(Inventory inventory) {
        for (int i = 0; i < grid.length; i++) {
            if (grid[i] != null) {
                inventory.add(grid[i]);
                grid[i] = null;
            }
        }
    }

    // ------------------------------------------------------------------ layout

    public static float slotCenterX(int index, float aspect) {
        if (index < 9) {
            return -0.40f + (index % 3) * 0.15f;
        }
        if (index == OUTPUT) {
            return 0.02f;
        }
        int slot = index - FIRST_INVENTORY;
        return -0.55f + (slot % 9) * 0.125f;
    }

    public static float slotCenterY(int index) {
        if (index < 9) {
            return 0.30f - (index / 3) * 0.15f;
        }
        if (index == OUTPUT) {
            return 0.30f;
        }
        int slot = index - FIRST_INVENTORY;
        return -0.10f - (slot / 9) * 0.15f;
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
