package dev.opencraft.render;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import dev.opencraft.world.Block;
import dev.opencraft.world.Blocks;

/**
 * The texture atlas, painted at runtime.
 *
 * <p>Every block owns one 16x16 tile, drawn procedurally from the block's base colour and
 * texture style with a deterministic hash so the look never changes between launches. No
 * third party image is loaded, which keeps the art pipeline entirely independent.</p>
 */
public final class TextureAtlas {

    public static final int TILE_PX = 16;
    /**
     * The grid is sized from the registry instead of being fixed at 32 by 32 tiles.
     *
     * <p>The tile index was {@code i % (32 * 32)}, so the 1025th block would have been painted
     * over the first block's tile and the two would have shared a texture without any error. The
     * grid is now the smallest power of two that holds every block plus one neutral tile, and the
     * atlas refuses to start instead of wrapping if that would need more than 128 tiles a side,
     * which is 2048 pixels: the smallest maximum texture size a GLES2 device may report.</p>
     */
    private static final int MIN_GRID = 32;
    private static final int MAX_GRID = 128;

    private final int grid;
    private final int size;
    private final int[] tileOf;
    private final int entityTile;
    private int textureId;

    public TextureAtlas() {
        int needed = Blocks.count() + 1;
        int side = MIN_GRID;
        while (side * side < needed) side *= 2;
        if (side > MAX_GRID) {
            throw new IllegalStateException("the atlas needs " + needed + " tiles, more than the "
                    + (MAX_GRID * MAX_GRID) + " a " + MAX_GRID + " by " + MAX_GRID
                    + " tile grid holds");
        }
        grid = side;
        size = side * TILE_PX;

        tileOf = new int[Math.max(1, Blocks.count())];
        byte[] pixels = new byte[size * size * 4];
        for (int i = 0; i < Blocks.count(); i++) {
            tileOf[i] = i;
            paintTile(pixels, i, Blocks.get(i));
        }
        // One neutral tile for entity boxes; the mob's colour is applied as a vertex tint.
        entityTile = Blocks.count();
        paintPlainTile(pixels, entityTile, 0xFFFFFF);
        textureId = upload(pixels);
    }

    public int entityTile() {
        return entityTile;
    }

    public float u0(int tile) {
        return (tile % grid + 0.02f) / grid;
    }

    public float u1(int tile) {
        return (tile % grid + 0.98f) / grid;
    }

    public float v0(int tile) {
        return (tile / grid + 0.02f) / grid;
    }

    public float v1(int tile) {
        return (tile / grid + 0.98f) / grid;
    }

    private void paintPlainTile(byte[] pixels, int tile, int argb) {
        int col = tile % grid;
        int row = tile / grid;
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        for (int y = 0; y < TILE_PX; y++) {
            for (int x = 0; x < TILE_PX; x++) {
                int shade = 235 + ((hash(argb, x, y) & 15) * 2) / 3;
                int index = ((row * TILE_PX + y) * size + (col * TILE_PX + x)) * 4;
                pixels[index] = (byte) Math.min(255, r * shade / 240);
                pixels[index + 1] = (byte) Math.min(255, g * shade / 240);
                pixels[index + 2] = (byte) Math.min(255, b * shade / 240);
                pixels[index + 3] = (byte) 255;
            }
        }
    }

    public int textureId() {
        return textureId;
    }

    public int tileOf(Block block) {
        return block.id >= 0 && block.id < tileOf.length ? tileOf[block.id] : 0;
    }

    public float u0(Block block) {
        return u0(tileOf(block));
    }

    public float u1(Block block) {
        return u1(tileOf(block));
    }

    public float v0(Block block) {
        return v0(tileOf(block));
    }

    public float v1(Block block) {
        return v1(tileOf(block));
    }

    private void paintTile(byte[] pixels, int tile, Block block) {
        int col = tile % grid;
        int row = tile / grid;
        int baseR = (block.color >> 16) & 0xFF;
        int baseG = (block.color >> 8) & 0xFF;
        int baseB = block.color & 0xFF;
        int keyHash = block.key.hashCode();

        for (int y = 0; y < TILE_PX; y++) {
            for (int x = 0; x < TILE_PX; x++) {
                int noise = hash(keyHash, x, y);
                // The visible contrast of a real texture: the old 0.94..1.06 range read as a
                // flat colour on a 16 pixel face, so the surfaces looked untextured.
                float shade = 0.82f + (noise & 31) / 31f * 0.30f;
                int alpha = 255;

                switch (block.style) {
                    case SOLID:
                        // Concrete: a fine speckle, because a flat fill reads as no texture.
                        if ((noise & 15) == 0) shade *= 0.86f;
                        else if ((noise & 15) == 1) shade *= 1.08f;
                        break;
                    case PLANK:
                        // Four boards with a dark seam and grain along each board.
                        if (y % 8 == 7) shade *= 0.60f;
                        else if (y % 8 == 0) shade *= 0.86f;
                        else if ((noise & 7) == 0) shade *= 0.82f;
                        break;
                    case LOG_SIDE:
                        // Vertical bark streaks with deep grooves.
                        if (x % 4 == 0) shade *= 0.62f;
                        else if (x % 4 == 1) shade *= 1.10f;
                        else if ((noise & 7) == 0) shade *= 0.84f;
                        break;
                    case LOG_TOP: {
                        double dx = x - 7.5;
                        double dy = y - 7.5;
                        double d = Math.sqrt(dx * dx + dy * dy);
                        shade = (d < 2.0 || (d > 3.5 && d < 4.5) || d > 6.5) ? 1.30f : 0.78f;
                        break;
                    }
                    case LEAVES:
                        if ((noise & 7) == 0) alpha = 0;
                        if ((noise & 7) == 1) shade *= 1.22f;
                        else shade *= 0.82f;
                        break;
                    case PLANT:
                    case FLOWER:
                    case CROP: {
                        alpha = plantAlpha(x, y, noise, block.style == TextureStyle.CROP);
                        if (block.style == TextureStyle.FLOWER && y > 8 && (noise & 3) == 0) {
                            shade = 1.35f;
                        }
                        break;
                    }
                    case ORE:
                        if ((noise & 31) < 8) shade = 1.75f;
                        else if ((noise & 31) < 11) shade = 0.58f;
                        break;
                    case LIQUID:
                        shade = 0.86f + (y & 3) * 0.06f;
                        // Translucent so the transparent pass can blend water over the floor.
                        alpha = 208;
                        break;
                    case BRICK: {
                        boolean mortar = y % 8 == 0 || (x + (y / 8) * 4) % 8 == 0;
                        shade = mortar ? 1.45f : (0.86f + ((noise >> 3) & 7) * 0.02f);
                        break;
                    }
                    case GLASS: {
                        boolean border = x == 0 || y == 0 || x == TILE_PX - 1 || y == TILE_PX - 1;
                        alpha = border ? 225 : 45;
                        break;
                    }
                    case CRAFTED: {
                        boolean border = x == 0 || y == 0 || x == TILE_PX - 1 || y == TILE_PX - 1;
                        if (border) shade *= 0.60f;
                        else if ((noise & 7) == 0) shade *= 0.88f;
                        break;
                    }
                    case WOOL:
                        shade *= 0.88f + (((x & 1) ^ (y & 1)) * 0.14f);
                        break;
                    case METAL:
                        if ((x + y) % 6 == 0) shade *= 1.32f;
                        else if ((x + y) % 6 == 1) shade *= 0.84f;
                        break;
                    case STONE_BRICK: {
                        boolean seam = y % 8 == 0 || ((x + (y / 8) * 8) % 16 == 0);
                        shade = seam ? 1.40f : (0.84f + ((noise >> 3) & 7) * 0.024f);
                        break;
                    }
                    case GRAINY:
                        // Stone and dirt: coarse speckles rather than a gentle noise.
                        if ((noise & 7) == 0) shade = 1.28f;
                        else if ((noise & 7) == 1) shade *= 0.68f;
                        break;
                    default:
                        break;
                }

                int r = clamp(baseR * shade);
                int g = clamp(baseG * shade);
                int b = clamp(baseB * shade);
                int index = ((row * TILE_PX + y) * size + (col * TILE_PX + x)) * 4;
                pixels[index] = (byte) r;
                pixels[index + 1] = (byte) g;
                pixels[index + 2] = (byte) b;
                pixels[index + 3] = (byte) alpha;
            }
        }
    }

    private static int plantAlpha(int x, int y, int noise, boolean crop) {
        if (crop) {
            return y > 9 || (noise & 3) != 0 ? 255 : 0;
        }
        // stalk
        if (x >= 7 && x <= 8 && y >= 2) return 255;
        // two leaves around the stalk
        int leaf = 4 - Math.abs(y - 9);
        if (leaf > 0 && Math.abs(x - 7) <= leaf) return 255;
        int leaf2 = 3 - Math.abs(y - 5);
        if (leaf2 > 0 && Math.abs(x - 8) <= leaf2 && (noise & 1) == 0) return 255;
        return 0;
    }

    private static int clamp(float value) {
        int v = (int) value;
        return v < 0 ? 0 : v > 255 ? 255 : v;
    }

    private static int hash(int seed, int x, int y) {
        int h = seed * 374761393 + x * 668265263 + y * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        return h ^ (h >>> 16);
    }

    private int upload(byte[] pixels) {
        int[] handle = new int[1];
        GLES20.glGenTextures(1, handle, 0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, handle[0]);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        ByteBuffer buffer = ByteBuffer.allocateDirect(pixels.length).order(ByteOrder.nativeOrder());
        buffer.put(pixels);
        buffer.position(0);
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, size, size, 0,
                GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buffer);
        return handle[0];
    }
}
