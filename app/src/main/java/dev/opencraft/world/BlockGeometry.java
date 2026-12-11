package dev.opencraft.world;

/**
 * The boxes a shaped block occupies, computed from its shape and meta value.
 *
 * <p>There are two sets. The visible boxes are what the mesher draws, and an open trapdoor or
 * gate is always visible. The collision boxes are what entities test against: a closed trapdoor
 * and a closed gate block movement, an open gate does not. Coordinates are block units relative
 * to the cell's minimum corner. Facing is 0 north, 1 east, 2 south, 3 west.</p>
 */
public final class BlockGeometry {

    /** Trapdoor plate thickness, 3/16 of a block. */
    public static final float TRAPDOOR_THICKNESS = 3f / 16f;
    /** Height of a fence gate panel, one and a half blocks. */
    public static final float FENCE_GATE_HEIGHT = 1.5f;
    /** Half the thickness of a gate panel, so the panel is an eighth of a block thick. */
    private static final float GATE_HALF = 1f / 16f;
    /** Pressure plate inset and height, measured from the reference model (1 px). */
    private static final float PLATE_INSET = 1f / 16f;
    private static final float PLATE_HEIGHT = 1f / 16f;
    /** Button box in 16ths, measured from the reference model: 5..11, 0..2, 6..10. */
    private static final float BUTTON_INSET = 5f / 16f;
    private static final float BUTTON_WIDE = 11f / 16f;
    private static final float BUTTON_NEAR = 6f / 16f;
    private static final float BUTTON_FAR = 10f / 16f;
    private static final float BUTTON_HEIGHT = 2f / 16f;
    /** A pressed button sinks one pixel, so it reads as pressed. */
    private static final float BUTTON_PRESSED = 1f / 16f;
    /** Tolerance for overlap, so a box that only touches a face does not count as a hit. */
    private static final double EPS = 1e-6;

    /** Upper bound on the boxes one cell emits, so callers can use a fixed buffer. */
    public static final int MAX_BOXES = 4;

    private BlockGeometry() {
    }

    /**
     * Writes the visible boxes for a shape and meta as {@code minX, minY, minZ, maxX, maxY, maxZ}
     * groups and returns how many were written. Shapes this class does not describe write nothing.
     */
    public static int boxes(BlockShape shape, int meta, float[] out) {
        switch (shape) {
            case TRAPDOOR:
                return trapdoor(meta, out);
            case FENCE_GATE:
                return fenceGate(meta, out);
            case BUTTON:
                return button(meta, out);
            case DOOR:
                return door(meta, out);
            case BED:
                return bed(meta, out);
            case PLATE:
                return put(out, 0, PLATE_INSET, 0f, PLATE_INSET,
                        1f - PLATE_INSET, PLATE_HEIGHT, 1f - PLATE_INSET);
            default:
                return 0;
        }
    }

    /**
     * Writes the collision boxes of a block at a meta value and returns how many were written.
     * A block that is not solid has none; a closed gate has its panel; an open gate has none.
     */
    public static int collisionBoxes(Block block, int meta, float[] out) {
        if (!block.solid) return 0;
        switch (block.shape) {
            case TRAPDOOR:
                return trapdoor(meta, out);
            case FENCE_GATE:
                return (meta & 1) == 1 ? 0 : fenceGate(meta, out);
            case BED:
                // Only the mattress collides, so a player or mob walks onto it without climbing.
                return put(out, 0, 0f, 3f / 16f, 0f, 1f, 9f / 16f, 1f);
            case PLATE:
                return put(out, 0, PLATE_INSET, 0f, PLATE_INSET,
                        1f - PLATE_INSET, PLATE_HEIGHT, 1f - PLATE_INSET);
            default:
                return put(out, 0, 0f, 0f, 0f, 1f, block.collisionHeight, 1f);
        }
    }

    /**
     * Whether box {@code index} of {@code boxes}, placed in the cell (bx, by, bz), overlaps the
     * region given by the min and max corners.
     */
    public static boolean overlaps(float[] boxes, int index, int bx, int by, int bz,
                                   double minX, double minY, double minZ,
                                   double maxX, double maxY, double maxZ) {
        int o = index * 6;
        return bx + boxes[o + 3] > minX + EPS && bx + boxes[o] < maxX - EPS
                && by + boxes[o + 4] > minY + EPS && by + boxes[o + 1] < maxY - EPS
                && bz + boxes[o + 5] > minZ + EPS && bz + boxes[o + 2] < maxZ - EPS;
    }

    private static int trapdoor(int meta, float[] out) {
        boolean open = (meta & 1) == 1;
        boolean top = (meta & 2) == 2;
        int facing = (meta >> 2) & 3;
        float t = TRAPDOOR_THICKNESS;
        if (!open) {
            // Flat on the bottom or the top half of the cell.
            return top ? put(out, 0, 0f, 1f - t, 0f, 1f, 1f, 1f)
                    : put(out, 0, 0f, 0f, 0f, 1f, t, 1f);
        }
        // Open, the plate stands on the side opposite its facing, where the hinge is.
        switch (facing) {
            case 0:
                return put(out, 0, 0f, 0f, 1f - t, 1f, 1f, 1f);
            case 1:
                return put(out, 0, 0f, 0f, 0f, t, 1f, 1f);
            case 2:
                return put(out, 0, 0f, 0f, 0f, 1f, 1f, t);
            default:
                return put(out, 0, 1f - t, 0f, 0f, 1f, 1f, 1f);
        }
    }

    /**
     * A button is drawn only, so the box is cosmetic: it sits on the face it was placed on.
     * A pressed button sinks one pixel into its face.
     */
    private static int button(int meta, float[] out) {
        boolean pressed = (meta & 1) == 1;
        int facing = (meta >> 1) & 3;
        boolean wall = (meta & 8) == 8;
        float top = pressed ? BUTTON_PRESSED : BUTTON_HEIGHT;
        if (!wall) {
            // On the floor, the measured box is 5..11 across and 6..10 deep.
            if (facing == 0 || facing == 2) {
                return put(out, 0, BUTTON_INSET, 0f, BUTTON_NEAR, BUTTON_WIDE, top, BUTTON_FAR);
            }
            return put(out, 0, BUTTON_NEAR, 0f, BUTTON_INSET, BUTTON_FAR, top, BUTTON_WIDE);
        }
        // On a wall the plate stands vertically on the side it faces, six pixels tall.
        float shallow = 2f / 16f;
        switch (facing) {
            case 0:
                return put(out, 0, BUTTON_INSET, 0f, 1f - shallow, BUTTON_WIDE, 1f, 1f);
            case 1:
                return put(out, 0, 1f - shallow, BUTTON_INSET, 0f, 1f, BUTTON_WIDE, 1f);
            case 2:
                return put(out, 0, BUTTON_INSET, 0f, 0f, BUTTON_WIDE, 1f, shallow);
            default:
                return put(out, 0, 0f, BUTTON_INSET, 0f, shallow, BUTTON_WIDE, 1f);
        }
    }

    /**
     * A door panel: a closed door lies along the side it faces, an open one has swung a quarter
     * turn to the hinge side. Both cells of the door use this, so the panel is continuous.
     */
    /**
     * A bed is two cells long: the mattress fills the footprint from three to nine pixels up, and
     * two three pixel legs stand at the end each half extends away from its partner.
     */
    private static int bed(int meta, float[] out) {
        boolean head = (meta & 2) == 2;
        int facing = (meta >> 2) & 3;
        // The head keeps its legs at the side it faces, the foot at the opposite side.
        int side = head ? facing : (facing + 2) & 3;
        int count = put(out, 0, 0f, 3f / 16f, 0f, 1f, 9f / 16f, 1f);
        float leg = 3f / 16f;
        switch (side) {
            case 0:
                count = put(out, count, 0f, 0f, 0f, leg, 3f / 16f, leg);
                return put(out, count, 1f - leg, 0f, 0f, 1f, 3f / 16f, leg);
            case 1:
                count = put(out, count, 1f - leg, 0f, 0f, 1f, 3f / 16f, leg);
                return put(out, count, 1f - leg, 0f, 1f - leg, 1f, 3f / 16f, 1f);
            case 2:
                count = put(out, count, 0f, 0f, 1f - leg, leg, 3f / 16f, 1f);
                return put(out, count, 1f - leg, 0f, 1f - leg, 1f, 3f / 16f, 1f);
            default:
                count = put(out, count, 0f, 0f, 0f, leg, 3f / 16f, leg);
                return put(out, count, 0f, 0f, 1f - leg, leg, 3f / 16f, 1f);
        }
    }

    private static int door(int meta, float[] out) {
        boolean open = (meta & 1) == 1;
        int facing = (meta >> 2) & 3;
        float t = DOOR_THICKNESS;
        switch (facing) {
            case 0:
                // Closed against the north side; open, it has swung to the west side.
                return open ? put(out, 0, 0f, 0f, 0f, t, 1f, 1f)
                        : put(out, 0, 0f, 0f, 0f, 1f, 1f, t);
            case 1:
                return open ? put(out, 0, 0f, 0f, 0f, 1f, 1f, t)
                        : put(out, 0, 1f - t, 0f, 0f, 1f, 1f, 1f);
            case 2:
                return open ? put(out, 0, 1f - t, 0f, 0f, 1f, 1f, 1f)
                        : put(out, 0, 0f, 0f, 1f - t, 1f, 1f, 1f);
            default:
                return open ? put(out, 0, 0f, 0f, 1f - t, 1f, 1f, 1f)
                        : put(out, 0, 0f, 0f, 0f, t, 1f, 1f);
        }
    }

    private static int fenceGate(int meta, float[] out) {
        boolean open = (meta & 1) == 1;
        int facing = (meta >> 2) & 3;
        float h = GATE_HALF;
        float height = FENCE_GATE_HEIGHT;
        // A closed panel is perpendicular to the facing: north or south spans X, east or west Z.
        boolean spansX = facing == 0 || facing == 2;
        if (!open) {
            return spansX ? put(out, 0, 0f, 0f, 0.5f - h, 1f, height, 0.5f + h)
                    : put(out, 0, 0.5f - h, 0f, 0f, 0.5f + h, height, 1f);
        }
        // Open, each half has swung round to lie along one end of the cell.
        if (spansX) {
            int n = put(out, 0, 0f, 0f, 0f, 2 * h, height, 1f);
            return put(out, n, 1f - 2 * h, 0f, 0f, 1f, height, 1f);
        }
        int n = put(out, 0, 0f, 0f, 0f, 1f, height, 2 * h);
        return put(out, n, 0f, 0f, 1f - 2 * h, 1f, height, 1f);
    }

    /** A door panel is three pixels thick, measured from the reference door model. */
    private static final float DOOR_THICKNESS = 3f / 16f;

    /** Writes one box at slot {@code count} and returns the new box count. */
    private static int put(float[] out, int count, float x0, float y0, float z0,
                           float x1, float y1, float z1) {
        int base = count * 6;
        out[base] = x0;
        out[base + 1] = y0;
        out[base + 2] = z0;
        out[base + 3] = x1;
        out[base + 4] = y1;
        out[base + 5] = z1;
        return count + 1;
    }
}
