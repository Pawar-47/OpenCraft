package dev.opencraft.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mob prototypes: the data half of a mob (size, health, speed, colours, drop).
 *
 * <p>Behaviour lives in {@link Mob}; this table is the register of creature kinds, so adding a
 * mob is a data row plus, at most, a branch in the behaviour switch.</p>
 */
public final class MobType {

    private static final List<MobType> ALL = new ArrayList<>();
    private static final Map<String, MobType> BY_KEY = new HashMap<>();

    public final int id;
    public final String key;
    public final String name;
    public final float health;
    public final float width;
    public final float height;
    public final float speed;
    public final int bodyColor;
    public final int headColor;
    public final boolean hostile;
    /** True for water life: it swims, never falls, and spawns inside water. */
    public boolean aquatic;
    public final String dropItem;
    public final int dropCount;

    /** Marks this prototype as water life and returns it, so the table stays one line each. */
    public MobType aquatic() {
        this.aquatic = true;
        return this;
    }

    private MobType(String key, String name, float health, float width, float height, float speed,
                    int bodyColor, int headColor, boolean hostile, String dropItem, int dropCount) {
        this.id = ALL.size();
        this.key = key;
        this.name = name;
        this.health = health;
        this.width = width;
        this.height = height;
        this.speed = speed;
        this.bodyColor = bodyColor;
        this.headColor = headColor;
        this.hostile = hostile;
        this.dropItem = dropItem;
        this.dropCount = dropCount;
        ALL.add(this);
        BY_KEY.put(key, this);
    }

    // Passive animals of the overworld surface.
    public static final MobType PIG = new MobType("pig", "Pig", 10f, 0.9f, 0.9f, 1.5f,
            0xE8A0A0, 0xF0B4B4, false, "porkchop", 1);
    public static final MobType COW = new MobType("cow", "Cow", 10f, 0.9f, 1.4f, 1.4f,
            0x4A3A2A, 0xE8E0D0, false, "beef", 1);
    public static final MobType SHEEP = new MobType("sheep", "Sheep", 8f, 0.9f, 1.3f, 1.4f,
            0xE8E8E8, 0xD8C8B8, false, "white_wool", 1);
    public static final MobType CHICKEN = new MobType("chicken", "Chicken", 4f, 0.4f, 0.7f, 1.3f,
            0xE8E8E8, 0xD8A03A, false, "chicken", 1);
    public static final MobType RABBIT = new MobType("rabbit", "Rabbit", 3f, 0.4f, 0.5f, 1.8f,
            0xA89478, 0xC8B8A0, false, "rabbit", 1);

    // Hostile mobs.
    public static final MobType ZOMBIE = new MobType("zombie", "Zombie", 20f, 0.6f, 1.95f, 1.1f,
            0x2E6A6A, 0x3A8A5A, true, "rotten_flesh", 1);
    public static final MobType SKELETON = new MobType("skeleton", "Skeleton", 20f, 0.6f, 1.95f, 1.2f,
            0xC8C8C0, 0xE8E8E0, true, "bone", 1);
    public static final MobType SPIDER = new MobType("spider", "Spider", 16f, 1.4f, 0.9f, 1.6f,
            0x3A2A2A, 0x5A3A3A, true, "string", 1);
    public static final MobType CREEPER = new MobType("creeper", "Creeper", 20f, 0.6f, 1.7f, 1.1f,
            0x5AA85A, 0x6AB86A, true, "gunpowder", 1);

    // The 26.4 ice cave hostile, measured from the reference: it spawns in ice_caves beside the
    // other monsters and drops rotten flesh and ice balls (entity loot table). Its health, size
    // and speed are approximations until its entity definition is measured.
    public static final MobType FROSTBITE = new MobType("frostbite", "Frostbite", 20f, 0.6f, 1.8f, 1.05f,
            0x9AC8E8, 0xC8E8F8, true, "ice_ball", 1);

    // Water life: it swims in three dimensions and spawns inside a water column.
    public static final MobType COD = new MobType("cod", "Cod", 3f, 0.5f, 0.4f, 1.3f,
            0x9C8A6A, 0xB8A888, false, "cod", 1).aquatic();
    public static final MobType SALMON = new MobType("salmon", "Salmon", 3f, 0.6f, 0.5f, 1.4f,
            0xA85A4A, 0xC88A6A, false, "salmon", 1).aquatic();
    public static final MobType TROPICAL_FISH = new MobType("tropical_fish", "Tropical Fish", 3f, 0.4f, 0.4f, 1.3f,
            0xE08A3A, 0xF0C85A, false, "tropical_fish", 1).aquatic();
    public static final MobType SQUID = new MobType("squid", "Squid", 10f, 0.8f, 0.8f, 1.1f,
            0x6A5A7A, 0x8A7A9A, false, "ink_sac", 1).aquatic();
    public static final MobType DOLPHIN = new MobType("dolphin", "Dolphin", 10f, 0.9f, 0.9f, 2.2f,
            0x8A9AA8, 0xA8B8C8, false, "cod", 1).aquatic();

    public static List<MobType> aquatics() {
        List<MobType> list = new ArrayList<>();
        for (MobType type : ALL) {
            if (type.aquatic) list.add(type);
        }
        return list;
    }

    public static List<MobType> all() {
        return Collections.unmodifiableList(ALL);
    }

    public static MobType byKey(String key) {
        return BY_KEY.get(key);
    }

    public static MobType get(int id) {
        return id >= 0 && id < ALL.size() ? ALL.get(id) : PIG;
    }

    public static List<MobType> passives() {
        List<MobType> list = new ArrayList<>();
        for (MobType type : ALL) {
            if (!type.hostile) list.add(type);
        }
        return list;
    }

    public static List<MobType> hostiles() {
        List<MobType> list = new ArrayList<>();
        for (MobType type : ALL) {
            if (type.hostile) list.add(type);
        }
        return list;
    }

    @Override
    public String toString() {
        return key;
    }
}
