package dev.opencraft.render;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Arrays;

import dev.opencraft.crafting.CraftingScreen;
import dev.opencraft.entity.Player;
import dev.opencraft.item.ItemStack;
import dev.opencraft.world.Block;
import dev.opencraft.world.Blocks;
import dev.opencraft.world.World;

/**
 * The heads-up display: crosshair, hotbar with the selected slot and the item's block colour,
 * health and hunger bars. Drawn as coloured quads in normalised device coordinates, which needs
 * no font and no extra textures.
 */
public final class HudRenderer {

    private static final int FLOATS_PER_VERTEX = 6; // x, y, r, g, b, a

    private static final String VERTEX_SOURCE =
            "attribute vec2 aPos;\n"
                    + "attribute vec4 aColor;\n"
                    + "varying vec4 vColor;\n"
                    + "void main() {\n"
                    + "  vColor = aColor;\n"
                    + "  gl_Position = vec4(aPos, 0.0, 1.0);\n"
                    + "}\n";

    private static final String FRAGMENT_SOURCE =
            "precision mediump float;\n"
            + "varying vec4 vColor;\n"
            + "void main() {\n"
            + "  gl_FragColor = vColor;\n"
            + "}\n";

    private int program;
    private int aPos;
    private int aColor;

    private float[] data = new float[512 * FLOATS_PER_VERTEX];
    private int size;
    private FloatBuffer buffer;
    private float aspect = 1.75f;

    /**
     * A 3x5 bitmap font, one five character string per glyph. Each character is a row and
     * '0'..'7' is a three bit pattern, so no font asset is needed.
     */
    private static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ .,:-/?!_";

    private static final String[] GLYPHS = {
            "75557", "26227", "71747", "71717", "55711", "74717", "74757", "71111", "75757",
            "75717",
            "75755", "65656", "74447", "65556", "74747", "74744", "74557", "55755", "72227",
            "11157", "55655", "44447", "57755", "65555", "75557", "75744", "75573", "75765",
            "74717", "72222", "55557", "55552", "55775", "55255", "55222", "71247",
            "00000", "00002", "00024", "02020", "00700", "11244", "71302", "22202", "00007"
    };

    public void onSurfaceCreated() {
        int vertex = compile(GLES20.GL_VERTEX_SHADER, VERTEX_SOURCE);
        int fragment = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SOURCE);
        program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, vertex);
        GLES20.glAttachShader(program, fragment);
        GLES20.glLinkProgram(program);
        int[] status = new int[1];
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0);
        if (status[0] == 0) {
            throw new IllegalStateException("hud shader link failed: "
                    + GLES20.glGetProgramInfoLog(program));
        }
        GLES20.glDeleteShader(vertex);
        GLES20.glDeleteShader(fragment);
        aPos = GLES20.glGetAttribLocation(program, "aPos");
        aColor = GLES20.glGetAttribLocation(program, "aColor");
        buffer = ByteBuffer.allocateDirect(data.length * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
    }

    public void draw(Player player, World world, float aspect, int chunks, int vertices,
                     boolean insideBlock, boolean underwater, int waterTint, String performance) {
        this.aspect = aspect;
        size = 0;

        // Inside water the whole screen takes a water tint, drawn before the HUD itself.
        if (underwater) {
            float r = ((waterTint >> 16) & 0xFF) / 255f;
            float g = ((waterTint >> 8) & 0xFF) / 255f;
            float b = (waterTint & 0xFF) / 255f;
            rect(0f, 0f, 1.05f, 1.05f, r * 0.45f, g * 0.55f, b * 0.75f, 0.55f);
        }

        // crosshair: two thin bars at the centre
        float arm = 0.010f;
        float thickness = 0.0014f;
        rect(0f, 0f, arm, thickness, 1f, 1f, 1f, 0.85f);
        rect(0f, 0f, thickness, arm, 1f, 1f, 1f, 0.85f);

        // hotbar: nine slots across the bottom
        float slot = 0.072f;
        float totalWidth = slot * 9f;
        float left = -totalWidth / 2f;
        float bottom = -0.94f;
        rect(0f, bottom + slot / 2f, totalWidth / 2f + 0.006f, slot / 2f + 0.006f,
                0f, 0f, 0f, 0.45f);
        for (int i = 0; i < 9; i++) {
            float x = left + slot * (i + 0.5f);
            boolean selected = i == player.inventory.selected;
            rect(x, bottom + slot / 2f, slot / 2f - 0.004f, slot / 2f - 0.004f,
                    0.1f, 0.1f, 0.1f, selected ? 0.55f : 0.3f);
            ItemStack stack = player.inventory.get(i);
            Block block = stack == null ? null : Blocks.get(blockIdOf(stack));
            if (block != null && !block.isAir()) {
                int color = block.color;
                rect(x, bottom + slot / 2f, slot / 2f - 0.012f, slot / 2f - 0.012f,
                        ((color >> 16) & 0xFF) / 255f,
                        ((color >> 8) & 0xFF) / 255f,
                        (color & 0xFF) / 255f, 0.95f);
            }
            if (selected) {
                rect(x, bottom + slot * 1.02f, slot / 2f - 0.001f, 0.004f, 1f, 1f, 1f, 0.9f);
            }
        }

        // Ten hearts on the left and ten hunger icons on the right, as the reference draws them.
        // A bar here was the red and brown line reported from the phone.
        int health = Math.round(Math.min(20f, Math.max(0f, player.health)));
        int food = Math.round(Math.min(20f, Math.max(0f, player.food)));
        for (int i = 0; i < 10; i++) {
            heart(-0.74f + i * 0.030f, -0.80f, Math.min(2, Math.max(0, health - i * 2)));
            hunger(0.74f - i * 0.030f, -0.80f, Math.min(2, Math.max(0, food - i * 2)));
        }

        // flight indicator: a small blue bar under the crosshair
        if (player.flying) {
            rect(0f, -0.10f, 0.05f, 0.004f, 0.4f, 0.8f, 1f, 0.9f);
        }

        // debug text: position, biome, time and the selected item
        text("X " + Math.round(player.x) + " Y " + Math.round(player.y)
                        + " Z " + Math.round(player.z),
                -0.97f, 0.94f, 0.011f, 1f, 1f, 1f, 0.9f);
        text(world.generator().biomeAt((int) Math.floor(player.x), (int) Math.floor(player.z))
                        .key.replace('_', ' '),
                -0.97f, 0.86f, 0.011f, 0.85f, 0.95f, 0.85f, 0.9f);
        text("TIME " + (world.gameTime % World.DAY_LENGTH),
                -0.97f, 0.78f, 0.011f, 0.85f, 0.9f, 1f, 0.9f);
        text("MOBS " + world.mobs.count() + " ITEMS " + world.mobs.items().size()
                        + " CHUNKS " + chunks,
                -0.97f, 0.70f, 0.011f, 0.9f, 0.9f, 0.9f, 0.8f);
        text("VERTS " + vertices + " EYE " + (insideBlock ? "IN BLOCK" : "FREE"),
                -0.97f, 0.62f, 0.011f, 0.9f, 0.95f, 0.9f, 0.8f);
        // Frame rate and heap, so a screenshot from a phone says how the build is doing.
        text(performance, -0.97f, 0.54f, 0.011f, 0.95f, 0.9f, 0.7f, 0.8f);

        ItemStack selected = player.inventory.selectedStack();
        if (selected != null) {
            text(selected.name(), -0.16f, -0.72f, 0.013f, 1f, 1f, 1f, 0.95f);
        }

        if (world.crafting.open) {
            drawCrafting(world, player);
        }

        int vertexCount = size / FLOATS_PER_VERTEX;
        if (vertexCount == 0) return;
        buffer.clear();
        buffer.put(data, 0, size);
        buffer.flip();

        GLES20.glUseProgram(program);
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthMask(false);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);

        buffer.position(0);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 24, buffer);
        buffer.position(2);
        GLES20.glEnableVertexAttribArray(aColor);
        GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, 24, buffer);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount);
        GLES20.glDisableVertexAttribArray(aPos);
        GLES20.glDisableVertexAttribArray(aColor);

        GLES20.glDepthMask(true);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glDisable(GLES20.GL_BLEND);
    }

    /** One heart: two lobes and a point. {@code full} is 2 for a full heart, 1 for a half, 0 empty. */
    private void heart(float x, float y, int full) {
        float s = 0.0085f;
        if (full <= 0) {
            rect(x - s * 0.58f, y + s * 0.45f, s * 0.52f, s * 0.52f, 0.13f, 0.13f, 0.13f, 0.55f);
            rect(x + s * 0.58f, y + s * 0.45f, s * 0.52f, s * 0.52f, 0.13f, 0.13f, 0.13f, 0.55f);
            rect(x, y - s * 0.45f, s * 1.02f, s * 0.52f, 0.13f, 0.13f, 0.13f, 0.55f);
            return;
        }
        float r = 0.82f;
        float g = 0.14f;
        float b = 0.14f;
        if (full > 1) {
            rect(x - s * 0.58f, y + s * 0.45f, s * 0.52f, s * 0.52f, r, g, b, 0.95f);
            rect(x, y - s * 0.45f, s * 1.02f, s * 0.52f, r, g, b, 0.95f);
        } else {
            rect(x - s * 1.02f, y - s * 0.45f, s * 0.30f, s * 0.52f, r, g, b, 0.95f);
        }
        rect(x + s * 0.58f, y + s * 0.45f, s * 0.52f, s * 0.52f, r, g, b, 0.95f);
        rect(x + s * 0.45f, y - s * 0.45f, s * 0.55f, s * 0.52f, r, g, b, 0.95f);
    }

    /** One hunger icon: a drumstick with its meat and bone. */
    private void hunger(float x, float y, int full) {
        float s = 0.0085f;
        float r = full > 0 ? 0.74f : 0.13f;
        float g = full > 0 ? 0.44f : 0.13f;
        float b = full > 0 ? 0.18f : 0.13f;
        float a = full > 0 ? 0.95f : 0.55f;
        rect(x - s * 0.35f, y + s * 0.30f, s * 0.75f, s * 0.65f, r, g, b, a);
        rect(x + s * 0.65f, y - s * 0.65f, s * 0.42f, s * 0.42f, 0.92f, 0.90f, 0.80f, a);
    }

    private static int blockIdOf(ItemStack stack) {
        if (stack.item() == null) return 0;
        return stack.item().blockId;
    }

    /** The crafting panel: a 3x3 grid, the output slot, then the 27 inventory slots and hotbar. */
    private void drawCrafting(World world, Player player) {
        rect(0f, 0f, 0.72f, 0.63f, 0.06f, 0.07f, 0.09f, 0.96f);
        text("CRAFTING", -0.66f, 0.59f, 0.013f, 1f, 1f, 1f, 0.95f);
        for (int i = 0; i < 9; i++) {
            drawSlot(i, world.crafting.grid[i], false);
        }
        drawSlot(CraftingScreen.OUTPUT, world.crafting.preview(), true);
        for (int i = 0; i < CraftingScreen.INVENTORY_SLOTS; i++) {
            drawSlot(CraftingScreen.FIRST_INVENTORY + i, player.inventory.get(i), false);
        }
        ItemStack cursor = world.crafting.cursor;
        if (cursor != null) {
            float halfWidth = CraftingScreen.halfWidth(aspect);
            float halfHeight = CraftingScreen.halfHeight();
            rect(world.crafting.cursorX, world.crafting.cursorY, halfWidth, halfHeight,
                    0.3f, 0.3f, 0.34f, 0.9f);
            int color = 0xBFBFBF;
            if (cursor.item() != null && cursor.item().blockId != 0) {
                color = Blocks.get(cursor.item().blockId).color;
            }
            rect(world.crafting.cursorX, world.crafting.cursorY,
                    halfWidth * 0.78f, halfHeight * 0.78f,
                    ((color >> 16) & 0xFF) / 255f,
                    ((color >> 8) & 0xFF) / 255f,
                    (color & 0xFF) / 255f, 0.96f);
            if (cursor.count > 1) {
                text("" + cursor.count, world.crafting.cursorX + halfWidth * 0.2f,
                        world.crafting.cursorY + halfHeight * 0.8f, 0.010f, 1f, 1f, 1f, 0.95f);
            }
        }
    }

    private void drawSlot(int index, ItemStack stack, boolean output) {
        float cx = CraftingScreen.slotCenterX(index, aspect);
        float cy = CraftingScreen.slotCenterY(index);
        float halfWidth = CraftingScreen.halfWidth(aspect);
        float halfHeight = CraftingScreen.halfHeight();
        rect(cx, cy, halfWidth, halfHeight,
                output ? 0.16f : 0.26f, output ? 0.30f : 0.27f, output ? 0.18f : 0.32f, 0.92f);
        if (stack == null) return;
        int color = 0xBFBFBF;
        if (stack.item() != null && stack.item().blockId != 0) {
            color = Blocks.get(stack.item().blockId).color;
        }
        rect(cx, cy, halfWidth * 0.74f, halfHeight * 0.74f,
                ((color >> 16) & 0xFF) / 255f,
                ((color >> 8) & 0xFF) / 255f,
                (color & 0xFF) / 255f, 0.96f);
        // The stack size, bottom right of the slot as the reference draws it.
        if (stack.count > 1) {
            text("" + stack.count, cx + halfWidth * 0.15f, cy + halfHeight * 0.85f,
                    0.010f, 1f, 1f, 1f, 0.95f);
        }
    }

    /** Draws text with the 3x5 font, one quad per lit glyph pixel. */
    private void text(String value, float x, float topY, float pixelHeight,
                      float r, float g, float b, float a) {
        float pixelWidth = pixelHeight / aspect;
        float cursor = x;
        String upper = value.toUpperCase(java.util.Locale.US);
        for (int i = 0; i < upper.length(); i++) {
            String rows = glyph(upper.charAt(i));
            for (int row = 0; row < 5; row++) {
                int bits = rows.charAt(row) - '0';
                for (int column = 0; column < 3; column++) {
                    if ((bits & (4 >> column)) == 0) continue;
                    rect(cursor + pixelWidth * (column + 0.5f),
                            topY - pixelHeight * (row + 0.5f),
                            pixelWidth * 0.5f, pixelHeight * 0.5f, r, g, b, a);
                }
            }
            cursor += pixelWidth * 4f;
        }
    }

    private static String glyph(char c) {
        int index = ALPHABET.indexOf(c);
        return index < 0 ? "00000" : GLYPHS[index];
    }

    /** Adds one axis-aligned rectangle centred on (cx, cy) in NDC. */
    private void rect(float cx, float cy, float halfWidth, float halfHeight,
                      float r, float g, float b, float a) {
        float x0 = cx - halfWidth;
        float x1 = cx + halfWidth;
        float y0 = cy - halfHeight;
        float y1 = cy + halfHeight;
        vertex(x0, y0, r, g, b, a);
        vertex(x1, y0, r, g, b, a);
        vertex(x1, y1, r, g, b, a);
        vertex(x0, y0, r, g, b, a);
        vertex(x1, y1, r, g, b, a);
        vertex(x0, y1, r, g, b, a);
    }

    private void vertex(float x, float y, float r, float g, float b, float a) {
        if (size + FLOATS_PER_VERTEX > data.length) {
            data = Arrays.copyOf(data, data.length * 2);
            buffer = ByteBuffer.allocateDirect(data.length * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
        }
        data[size++] = x;
        data[size++] = y;
        data[size++] = r;
        data[size++] = g;
        data[size++] = b;
        data[size++] = a;
    }

    private static int compile(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source);
        GLES20.glCompileShader(shader);
        int[] status = new int[1];
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0);
        if (status[0] == 0) {
            String log = GLES20.glGetShaderInfoLog(shader);
            GLES20.glDeleteShader(shader);
            throw new IllegalStateException("hud shader compile failed: " + log);
        }
        return shader;
    }
}
