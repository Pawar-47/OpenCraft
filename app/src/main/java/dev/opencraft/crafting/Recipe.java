package dev.opencraft.crafting;

import java.util.Arrays;
import java.util.Map;

import dev.opencraft.item.ItemStack;

/**
 * A crafting recipe: either shaped (a pattern placed anywhere in the grid, mirrored forms
 * accepted like the reference version) or shapeless (ingredients in any arrangement).
 */
public final class Recipe {

    public final String[] pattern;
    public final Map<Character, Integer> key;
    public final ItemStack result;
    public final boolean shapeless;
    private final int[] shapelessIds;

    private Recipe(String[] pattern, Map<Character, Integer> key, ItemStack result,
                   boolean shapeless, int[] shapelessIds) {
        this.pattern = pattern;
        this.key = key;
        this.result = result;
        this.shapeless = shapeless;
        this.shapelessIds = shapelessIds;
    }

    public static Recipe shaped(String[] pattern, Map<Character, Integer> key, int resultId, int count) {
        return new Recipe(pattern, key, new ItemStack(resultId, count), false, null);
    }

    public static Recipe shapeless(int resultId, int count, int... ingredientIds) {
        int[] sorted = ingredientIds.clone();
        Arrays.sort(sorted);
        return new Recipe(new String[0], null, new ItemStack(resultId, count), true, sorted);
    }

    /**
     * @param grid nine slots, row major, empty slots as {@code null}
     * @return the crafted stack, or {@code null} when nothing matches
     */
    public ItemStack match(ItemStack[] grid) {
        if (shapeless) {
            int[] present = new int[9];
            int size = 0;
            for (ItemStack stack : grid) {
                if (stack != null) present[size++] = stack.itemId;
            }
            if (size != shapelessIds.length) return null;
            int[] sorted = Arrays.copyOf(present, size);
            Arrays.sort(sorted);
            return Arrays.equals(sorted, shapelessIds) ? result.copy() : null;
        }

        int rows = pattern.length;
        int cols = pattern[0].length();
        for (int oy = 0; oy + rows <= 3; oy++) {
            for (int ox = 0; ox + cols <= 3; ox++) {
                if (fits(grid, ox, oy, rows, cols, false)) return result.copy();
                if (fits(grid, ox, oy, rows, cols, true)) return result.copy();
            }
        }
        return null;
    }

    private boolean fits(ItemStack[] grid, int ox, int oy, int rows, int cols, boolean mirrored) {
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                int px = x - ox;
                int py = y - oy;
                Integer expected = null;
                if (px >= 0 && px < cols && py >= 0 && py < rows) {
                    int column = mirrored ? cols - 1 - px : px;
                    char symbol = pattern[py].charAt(column);
                    if (symbol != ' ') expected = key.get(symbol);
                }
                ItemStack slot = grid[y * 3 + x];
                if (expected == null) {
                    if (slot != null) return false;
                } else if (slot == null || slot.itemId != expected) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public String toString() {
        return (shapeless ? "shapeless " : "shaped ") + result;
    }
}
