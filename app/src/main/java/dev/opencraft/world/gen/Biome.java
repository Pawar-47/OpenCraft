package dev.opencraft.world.gen;

/**
 * A biome as data: climate, surface materials, vegetation and colour identity.
 *
 * <p>Biomes are descriptors used by the generator and (later phases) by mob spawning,
 * weather, foliage tinting, ambient sound and structure placement.</p>
 */
public final class Biome {

    public String key;
    public String name;
    public String category;

    /** Climate in [-1,1]; drives the generator's biome table. */
    public float temperature;
    public float downfall;

    /** Block ids for the top layer and the three layers below it. */
    public int surface;
    public int subsurface;
    public int underwater;
    /** Block placed as a thin layer directly above the surface (snow), 0 for none. */
    public int topLayer;

    /** Tree identity: oak, birch, spruce, jungle, acacia, dark_oak, cherry, cactus or none. */
    public String tree = "none";
    public int logId;
    public int leavesId;

    /** Density per column for trees and ground cover. */
    public float treeChance;
    public float grassChance = 0.06f;
    public float flowerChance = 0.012f;
    /** Extra ground cover placed in this biome (dead bush, mushrooms, cactus). */
    public int extraPlant;

    /** Tint colours used by foliage, grass and water rendering. */
    public int grassTint = 0x91BD59;
    public int foliageTint = 0x77AB2F;
    public int waterTint = 0x3F76E4;
    public int fogTint = 0xC0D8FF;

    /** True when precipitation falls as snow. */
    public boolean snowy;

    Biome(String key, String name, String category) {
        this.key = key;
        this.name = name;
        this.category = category;
    }

    public Biome climate(float temperature, float downfall) {
        this.temperature = temperature;
        this.downfall = downfall;
        return this;
    }

    public Biome ground(int surface, int subsurface, int underwater) {
        this.surface = surface;
        this.subsurface = subsurface;
        this.underwater = underwater;
        return this;
    }

    public Biome trees(String tree, int logId, int leavesId, float chance) {
        this.tree = tree;
        this.logId = logId;
        this.leavesId = leavesId;
        this.treeChance = chance;
        return this;
    }

    public Biome cover(float grass, float flowers, int extraPlant) {
        this.grassChance = grass;
        this.flowerChance = flowers;
        this.extraPlant = extraPlant;
        return this;
    }

    public Biome tints(int grass, int foliage, int water) {
        this.grassTint = grass;
        this.foliageTint = foliage;
        this.waterTint = water;
        return this;
    }

    public Biome snow() {
        this.snowy = true;
        return this;
    }

    @Override
    public String toString() {
        return key;
    }
}
