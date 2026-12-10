package dev.opencraft.world;

/**
 * The geometry family of a block. The mesher turns a shape plus the block's meta value into
 * boxes, so a stair is a stair and a slab is half a block instead of a full cube.
 */
public enum BlockShape {
    /** A full cube. */
    CUBE,
    /** Half a block: meta 0 is the bottom half, meta 1 the top half. */
    SLAB,
    /** Bottom half plus a raised half on one side: meta 0..3 picks the raised side. */
    STAIRS,
    /** A centre post with arms toward neighbouring solids. */
    FENCE,
    /** A thicker post with taller arms, the wall family. */
    WALL,
    /** A thin plate that meets its neighbours. */
    PANE,
    /** A thin layer on top of the block below. */
    CARPET,
    /** Two crossed planes, the plant model. */
    CROSS
}
