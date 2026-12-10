package dev.opencraft.item;

/**
 * The player inventory: 36 main slots (0..8 are the hotbar) plus four armour slots and the
 * off hand, mirroring the reference version's layout so slot indices stay meaningful.
 */
public final class Inventory {

    public static final int MAIN_SIZE = 36;
    public static final int HOTBAR_SIZE = 9;

    private final ItemStack[] main = new ItemStack[MAIN_SIZE];
    private final ItemStack[] armor = new ItemStack[4];
    private ItemStack offhand;

    /** Selected hotbar index 0..8. */
    public int selected;

    public ItemStack get(int slot) {
        return slot >= 0 && slot < MAIN_SIZE ? main[slot] : null;
    }

    public void set(int slot, ItemStack stack) {
        if (slot >= 0 && slot < MAIN_SIZE) main[slot] = stack;
    }

    public ItemStack getArmor(int slot) {
        return slot >= 0 && slot < 4 ? armor[slot] : null;
    }

    public void setArmor(int slot, ItemStack stack) {
        if (slot >= 0 && slot < 4) armor[slot] = stack;
    }

    public ItemStack getOffhand() {
        return offhand;
    }

    public void setOffhand(ItemStack stack) {
        offhand = stack;
    }

    public ItemStack selectedStack() {
        return main[selected];
    }

    public void selectSlot(int slot) {
        if (slot >= 0 && slot < HOTBAR_SIZE) selected = slot;
    }

    public void scroll(int direction) {
        selected = (selected + direction + HOTBAR_SIZE) % HOTBAR_SIZE;
    }

    /** Adds a stack, merging into existing stacks first. Returns false when full. */
    public boolean add(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return true;
        for (int i = 0; i < MAIN_SIZE && stack.count > 0; i++) {
            ItemStack slot = main[i];
            if (slot != null && slot.sameItem(stack) && slot.count < slot.maxStack()) {
                int room = slot.maxStack() - slot.count;
                int moved = Math.min(room, stack.count);
                slot.count += moved;
                stack.count -= moved;
            }
        }
        for (int i = 0; i < MAIN_SIZE && stack.count > 0; i++) {
            if (main[i] == null) {
                main[i] = stack.copy();
                stack.count = 0;
            }
        }
        return stack.count == 0;
    }

    /** Removes one item from a slot, clearing it when it runs out. */
    public ItemStack removeOne(int slot) {
        ItemStack stack = get(slot);
        if (stack == null) return null;
        ItemStack single = new ItemStack(stack.itemId, 1);
        single.damage = stack.damage;
        stack.count--;
        if (stack.count <= 0) main[slot] = null;
        return single;
    }

    public boolean consumeSelected(int amount) {
        ItemStack stack = selectedStack();
        if (stack == null || stack.count < amount) return false;
        stack.count -= amount;
        if (stack.count <= 0) main[selected] = null;
        return true;
    }

    public void clear() {
        for (int i = 0; i < MAIN_SIZE; i++) main[i] = null;
        for (int i = 0; i < 4; i++) armor[i] = null;
        offhand = null;
    }
}
