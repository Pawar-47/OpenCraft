package dev.opencraft.world;

import dev.opencraft.render.TextureStyle;

/**
 * An immutable block prototype.
 *
 * <p>A block is the static definition (hardness, light, texture style, collision flags);
 * per-position variation lives in the chunk's meta array, so one prototype covers every
 * block state of that block. {@link #states} records how many block states the reference
 * version defines for it, which drives the state id space (block id &lt;&lt; 4 | meta).</p>
 */
public final class Block {

    /** Maximum number of meta values a single block may define. */
    public static final int MAX_STATES = 16;

    public final int id;
    public final String key;
    public final String name;

    /** Seconds to break by hand divided by tool multiplier, mirroring vanilla hardness. */
    public final float hardness;
    /** Explosion resistance. */
    public final float resistance;
    /** Light level emitted, 0..15. */
    public final int light;
    /** Occupies a full cube: collides and supports. */
    public final boolean solid;
    /** Blocks light and hides the neighbouring face. */
    public final boolean opaque;
    /** Alpha tested rendering. */
    public final boolean cutout;
    /** Flows and can be swum in. */
    public final boolean liquid;
    /** Rendered as a cross model and replaces itself. */
    public final boolean plant;
    /** Falls when unsupported (sand, gravel). */
    public final boolean gravity;
    /** Can be replaced by placing another block (air, grass, water). */
    public final boolean replaceable;
    /** Base colour used by the procedural atlas. */
    public final int color;
    public final TextureStyle style;
    /** Number of block states defined in the reference version, 1..16. */
    public final int states;
    /** Geometry family used by the mesher. */
    public final BlockShape shape;
    /** Height of the collision box measured from the block's base, 0..1. */
    public final float collisionHeight;

    Block(int id, String key, String name, float hardness, float resistance, int light,
          boolean solid, boolean opaque, boolean cutout, boolean liquid, boolean plant,
          boolean gravity, boolean replaceable, int color, TextureStyle style, int states,
          BlockShape shape, float collisionHeight) {
        this.id = id;
        this.key = key;
        this.name = name;
        this.hardness = hardness;
        this.resistance = resistance;
        this.light = light;
        this.solid = solid;
        this.opaque = opaque;
        this.cutout = cutout;
        this.liquid = liquid;
        this.plant = plant;
        this.gravity = gravity;
        this.replaceable = replaceable;
        this.color = color;
        this.style = style;
        this.states = states;
        this.shape = shape;
        this.collisionHeight = collisionHeight;
    }

    public boolean isAir() {
        return id == 0;
    }

    /** Packs this block and a meta value into a 16 bit block state id space entry. */
    public int state(int meta) {
        return (id << 4) | (meta & (MAX_STATES - 1));
    }

    public static int blockOf(int state) {
        return state >> 4;
    }

    public static int metaOf(int state) {
        return state & (MAX_STATES - 1);
    }

    @Override
    public String toString() {
        return key;
    }
}
