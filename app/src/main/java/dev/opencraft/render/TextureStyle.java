package dev.opencraft.render;

/**
 * Describes how the procedural texture atlas paints a block's tile.
 *
 * <p>Every texture in this project is generated at runtime from a base colour plus one of
 * these drawing styles, so the game ships no third party artwork at all.</p>
 */
public enum TextureStyle {
    /** Flat noise, used for stone-like blocks. */
    SOLID,
    /** Heavier grain, used for dirt, sand and gravel. */
    GRAINY,
    /** Horizontal boards with dark seams. */
    PLANK,
    /** Vertical bark lines. */
    LOG_SIDE,
    /** Concentric rings. */
    LOG_TOP,
    /** Alpha-cutout foliage. */
    LEAVES,
    /** Alpha-cutout cross model plants. */
    PLANT,
    /** Stone base with mineral speckles. */
    ORE,
    /** Animated-looking liquid surface. */
    LIQUID,
    /** Mortared bricks. */
    BRICK,
    /** Transparent pane. */
    GLASS,
    /** Crafted panel with a border. */
    CRAFTED,
    /** Woven fabric. */
    WOOL,
    /** Rows of crops. */
    CROP,
    /** Flower on a stem. */
    FLOWER,
    /** Metal with highlight streaks. */
    METAL,
    /** Bark-free log cross section for planks-adjacent blocks. */
    STONE_BRICK
}
