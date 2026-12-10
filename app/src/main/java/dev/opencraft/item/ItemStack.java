package dev.opencraft.item;

/** A stack of items: item id, count and damage. */
public final class ItemStack {

    public final int itemId;
    public int count;
    public int damage;

    public ItemStack(int itemId, int count) {
        this.itemId = itemId;
        this.count = count;
    }

    public Items.Item item() {
        return Items.get(itemId);
    }

    public String name() {
        Items.Item item = item();
        return item == null ? "unknown" : item.name;
    }

    public int maxStack() {
        Items.Item item = item();
        return item == null ? 64 : item.maxStack;
    }

    public boolean sameItem(ItemStack other) {
        return other != null && other.itemId == itemId && other.damage == damage;
    }

    public boolean isEmpty() {
        return count <= 0;
    }

    public ItemStack copy() {
        ItemStack copy = new ItemStack(itemId, count);
        copy.damage = damage;
        return copy;
    }

    public ItemStack split(int amount) {
        int taken = Math.min(amount, count);
        count -= taken;
        return new ItemStack(itemId, taken);
    }

    @Override
    public String toString() {
        return count + "x " + name();
    }
}
