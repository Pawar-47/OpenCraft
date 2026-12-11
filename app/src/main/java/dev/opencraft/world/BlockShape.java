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
    CROSS,
    /**
     * A thin plate on the bottom or top half of the cell. Meta bit 0 is open, bit 1 the top half,
     * bits 2..3 the facing (0 north, 1 east, 2 south, 3 west). Open, the plate stands on the side
     * opposite the facing, where the hinge is.
     */
    TRAPDOOR,
    /**
     * A one-block gate. Meta bit 0 is open, bits 2..3 the facing. Closed it is a 1.5 block
     * barrier; open it is walkable and drawn swung aside.
     */
    FENCE_GATE,
    /**
     * A small plate on the face it is attached to. Meta bit 0 is pressed, bits 1..2 the
     * facing, bit 3 a wall attachment (otherwise the floor). Drawn only: never solid.
     */
    BUTTON,
    /**
     * A flat plate an entity stands on. Meta bit 0 is pressed by a player or mob on it.
     * Measured from the reference model: 1/16 inset, 1/16 high.
     */
    PLATE,
    /**
     * A door panel, three pixels thick and two cells high. Meta bit 0 is open, bit 1 the upper
     * half and bits 2..3 the facing. The hinge side is fixed rather than left or right.
     */
    DOOR,
    /**
     * A bed, two cells long. Meta bit 0 is occupied, bit 1 the head part and bits 2..3 the
     * facing. Measured from the reference models: a 3..9 pixel mattress with two 3 pixel legs
     * at the far end of each half.
     */
    BED,
    /**
     * A standing banner: a pole one and a half blocks high with the cloth hanging on the side
     * given by the meta (0 north, 1 east, 2 south, 3 west). The reference draws it from the block
     * entity, so it has no model to measure; the boxes are proportioned to the 1.5 block height
     * its item transformation declares.
     */
    BANNER,
    /**
     * A wall banner: the same cloth without the pole, lying flat against the wall behind it. The
     * meta is the side the cloth faces, so the wall is the opposite side.
     */
    WALL_BANNER,
    /**
     * A candle block, one to four candles. Meta bits 0..1 are the count minus one and bit 2 the
     * lit state. Measured from the reference templates: the candle boxes are two pixels square and
     * three, five or six pixels tall, each with a one pixel flame standing at its top.
     */
    CANDLE,
    /**
     * A candle on a cake. Meta bit 0 is the lit state. Measured from the reference template: a
     * cake plate 1..15 across and 8 pixels high, with one six pixel candle on it and its flame.
     */
    CANDLE_CAKE,
    /**
     * A cake, eaten a slice at a time. The meta is the bite count, 0 for a whole cake and 6 for
     * the last slice. Measured from the reference models: a plate 1..15 across, 8 pixels high,
     * whose left edge moves in two pixels per bite.
     */
    CAKE,
    /**
     * A bars block: a two pixel post crossed in the middle of the cell with a two pixel arm to
     * every side that has a block to connect to, all of it full height. Measured from the
     * reference templates: an arm is seven pixels long and two wide, and the post is two pixels.
     */
    BARS,
    /**
     * A torch standing on the floor: a two pixel post ten pixels tall in the middle of the cell.
     * Measured from `template_torch`. The wall form is a separate block in the reference, so it
     * is not part of this shape.
     */
    TORCH
}
