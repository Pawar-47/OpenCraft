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

    /** The movement stick: whether it is down, where it went down and where the finger is now. */
    public static boolean stickActive;
    public static float stickX;
    public static float stickY;
    public static float knobX;
    public static float knobY;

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

        // The movement stick, drawn where the finger went down.
        drawStick();

        // The hotbar as the reference draws it: a 182 by 22 panel at the bottom centre with nine
        // 20 pixel slots, and a 24 pixel selection frame drawn around the active slot.
        float unit = CraftingScreen.UNIT;
        float hotbarY = -1f + 11f * unit;
        rect(0f, hotbarY, 91f * unit / aspect, 11f * unit, 0f, 0f, 0f, 0.45f);
        for (int i = 0; i < 9; i++) {
            float cx = (-91f + 11f + 20f * i) * unit / aspect;
            rect(cx, hotbarY, 9f * unit / aspect, 9f * unit, 0.12f, 0.12f, 0.12f, 0.32f);
            ItemStack stack = player.inventory.get(i);
            Block block = stack == null ? null : Blocks.get(blockIdOf(stack));
            if (block != null && !block.isAir()) {
                int color = block.color;
                rect(cx, hotbarY, 8f * unit / aspect, 8f * unit,
                        ((color >> 16) & 0xFF) / 255f,
                        ((color >> 8) & 0xFF) / 255f,
                        (color & 0xFF) / 255f, 0.95f);
            }
        }
        frame((-91f + 11f + 20f * player.inventory.selected) * unit / aspect,
                hotbarY + unit, 12f * unit / aspect, 12f * unit,
                1.5f * unit / aspect, 1.5f * unit);

        // Ten hearts on the left and ten hunger icons on the right, each 9 pixels and 8 apart,
        // with the row centred 39 pixels above the bottom, as the reference draws them.
        int health = Math.round(Math.min(20f, Math.max(0f, player.health)));
        int food = Math.round(Math.min(20f, Math.max(0f, player.food)));
        // Each icon is 9 pixels across, so the shape helpers take half of that: at the icon size
        // they were drawn twice as wide as their slot and ran together into one band.
        float icon = 4.5f * unit;
        float iconY = -1f + 34.5f * unit;
        for (int i = 0; i < 10; i++) {
            // The hearts sit on the right of the hotbar and the hunger icons on the left.
            heart((91f - 4.5f - 8f * i) * unit / aspect, iconY,
                    Math.min(2, Math.max(0, health - i * 2)), icon);
            hunger((-91f + 4.5f + 8f * i) * unit / aspect, iconY,
                    Math.min(2, Math.max(0, food - i * 2)), icon);
        }

        // The experience bar directly above the hotbar: 182 by 5 pixels, dark, filled green,
        // with one notch per tenth of a level.
        float xpHalf = 91f * unit / aspect;
        float xpY = -1f + 29.5f * unit;
        rect(0f, xpY, xpHalf, 2.5f * unit, 0f, 0f, 0f, 0.55f);
        float filled = Math.min(1f, Math.max(0f, player.experienceProgress));
        if (filled > 0f) {
            rect(-xpHalf + xpHalf * filled, xpY, xpHalf * filled, 2f * unit,
                    0.32f, 0.85f, 0.16f, 0.95f);
        }
        for (int i = 1; i < 10; i++) {
            rect(-xpHalf + xpHalf * 2f * i / 10f, xpY, 0.6f * unit / aspect, 2.5f * unit,
                    0f, 0f, 0f, 0.45f);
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

    /** A white outline of four thin bars, the selection frame around the active hotbar slot. */
    private void frame(float cx, float cy, float halfWidth, float halfHeight,
                       float thicknessX, float thicknessY) {
        rect(cx, cy + halfHeight - thicknessY * 0.5f, halfWidth, thicknessY * 0.5f,
                1f, 1f, 1f, 0.92f);
        rect(cx, cy - halfHeight + thicknessY * 0.5f, halfWidth, thicknessY * 0.5f,
                1f, 1f, 1f, 0.92f);
        rect(cx - halfWidth + thicknessX * 0.5f, cy, thicknessX * 0.5f, halfHeight,
                1f, 1f, 1f, 0.92f);
        rect(cx + halfWidth - thicknessX * 0.5f, cy, thicknessX * 0.5f, halfHeight,
                1f, 1f, 1f, 0.92f);
    }

    /** One heart: two lobes and a point. {@code full} is 2 for a full heart, 1 for a half, 0 empty. */
    private void heart(float x, float y, int full, float s) {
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
    private void hunger(float x, float y, int full, float s) {
        float r = full > 0 ? 0.74f : 0.13f;
        float g = full > 0 ? 0.44f : 0.13f;
        float b = full > 0 ? 0.18f : 0.13f;
        float a = full > 0 ? 0.95f : 0.55f;
        rect(x - s * 0.35f, y + s * 0.30f, s * 0.75f, s * 0.65f, r, g, b, a);
        rect(x + s * 0.65f, y - s * 0.65f, s * 0.42f, s * 0.42f, 0.92f, 0.90f, 0.80f, a);
    }

    /**
     * The movement stick: a translucent disc where the finger went down with a lighter knob under
     * it, which is how the reference's touch interface shows the stick it has no fixed base for.
     */
    private void drawStick() {
        if (!stickActive) return;
        disc(stickX, stickY, 0.085f / aspect, 0.085f, 0.04f, 0.05f, 0.06f, 0.32f);
        disc(stickX, stickY, 0.070f / aspect, 0.070f, 0.10f, 0.11f, 0.13f, 0.24f);
        disc(knobX, knobY, 0.038f / aspect, 0.038f, 0.86f, 0.90f, 0.94f, 0.55f);
    }

    /** A disc made of stacked bars, because the HUD submits rectangles only. */
    private void disc(float cx, float cy, float halfWidth, float halfHeight,
                      float r, float g, float b, float a) {
        int bands = 11;
        float barHalfHeight = halfHeight / bands;
        for (int i = 0; i < bands; i++) {
            float t = (i + 0.5f) / bands * 2f - 1f;
            float width = (float) Math.sqrt(Math.max(0f, 1f - t * t)) * halfWidth;
            if (width <= 0f) continue;
            rect(cx, cy - t * halfHeight + barHalfHeight * 0.5f, width, barHalfHeight,
                    r, g, b, a);
        }
    }

    private static int blockIdOf(ItemStack stack) {
        if (stack.item() == null) return 0;
        return stack.item().blockId;
    }

    /**
     * The reference container screen: a 176 by 166 panel of #C6C6C6 with a white top left edge
     * and a dark bottom right one, a slot of 18 pixels for every cell, and the cursor stack. The
     * inventory screen carries the 2x2 grid, the armour slots, the off hand slot and the player
     * model area; the crafting table carries the 3x3 grid and its arrow.
     */
    private void drawCrafting(World world, Player player) {
        CraftingScreen gui = world.crafting;
        float halfWidth = gui.panelHalfWidth(aspect);
        float halfHeight = gui.panelHalfHeight();
        float pixelX = CraftingScreen.pixelWidth(aspect);
        float pixelY = CraftingScreen.pixelHeight();
        // The world behind the screen is dimmed, as the reference dims it.
        rect(0f, 0f, 1f, 1f, 0f, 0f, 0f, 0.55f);
        // The panel: light grey with a white top left bevel and a dark bottom right one.
        rect(0f, 0f, halfWidth, halfHeight, 0.776f, 0.776f, 0.776f, 1f);
        rect(0f, halfHeight - pixelY * 0.5f, halfWidth - pixelX, pixelY * 0.5f,
                1f, 1f, 1f, 1f);
        rect(-halfWidth + pixelX * 0.5f, 0f, pixelX * 0.5f, halfHeight - pixelY,
                1f, 1f, 1f, 1f);
        rect(0f, -halfHeight + pixelY * 0.5f, halfWidth - pixelX, pixelY * 0.5f,
                0.333f, 0.333f, 0.333f, 1f);
        rect(halfWidth - pixelX * 0.5f, 0f, pixelX * 0.5f, halfHeight - pixelY,
                0.333f, 0.333f, 0.333f, 1f);

        if (gui.table) {
            text("CRAFTING", gui.screenX(28f, aspect), gui.screenY(10f), 0.011f,
                    0.25f, 0.25f, 0.25f, 1f);
            // The arrow between the grid and the output, at the reference's own position.
            float arrowY = gui.screenY(43f);
            rect(gui.screenX(100f, aspect), arrowY, 10f * CraftingScreen.UNIT / aspect,
                    3f * CraftingScreen.UNIT, 0.45f, 0.45f, 0.45f, 1f);
            rect(gui.screenX(111f, aspect), arrowY, 3f * CraftingScreen.UNIT / aspect,
                    6f * CraftingScreen.UNIT, 0.45f, 0.45f, 0.45f, 1f);
        } else {
            // The player model area: the reference draws the player in it, this build has no
            // player model in the interface yet, so the frame is drawn and left empty.
            drawPlayerArea(gui, pixelX, pixelY);
            for (int slot = 0; slot < 4; slot++) {
                drawSlotAt(gui.screenX(CraftingScreen.armourX(slot) + 9f, aspect),
                        gui.screenY(CraftingScreen.armourY(slot) + 9f),
                        player.inventory.getArmor(slot));
            }
            drawSlotAt(gui.screenX(CraftingScreen.offhandX() + 9f, aspect),
                    gui.screenY(CraftingScreen.offhandY() + 9f), player.inventory.getOffhand());
        }

        for (int i = 0; i < gui.gridSlots(); i++) {
            drawSlot(gui, i, gui.grid[i]);
        }
        drawSlot(gui, CraftingScreen.OUTPUT, gui.preview());
        for (int i = 0; i < CraftingScreen.INVENTORY_SLOTS; i++) {
            drawSlot(gui, CraftingScreen.FIRST_INVENTORY + i, player.inventory.get(i));
        }
        // The active hotbar slot is marked, as the reference marks it.
        drawSlotSelection(gui, CraftingScreen.FIRST_INVENTORY + 27 + player.inventory.selected);

        ItemStack cursor = gui.cursor;
        if (cursor != null) {
            float itemWidth = CraftingScreen.itemHalfWidth(aspect);
            float itemHeight = CraftingScreen.itemHalfHeight();
            int color = 0xBFBFBF;
            if (cursor.item() != null && cursor.item().blockId != 0) {
                color = Blocks.get(cursor.item().blockId).color;
            }
            rect(gui.cursorX, gui.cursorY, itemWidth, itemHeight,
                    ((color >> 16) & 0xFF) / 255f,
                    ((color >> 8) & 0xFF) / 255f,
                    (color & 0xFF) / 255f, 0.96f);
            if (cursor.count > 1) {
                text("" + cursor.count, gui.cursorX + itemWidth * 0.2f,
                        gui.cursorY + itemHeight * 0.8f, 0.010f, 1f, 1f, 1f, 0.95f);
            }
        }
    }

    /** The framed area the reference fills with the player's own model. */
    private void drawPlayerArea(CraftingScreen gui, float pixelX, float pixelY) {
        float left = gui.screenX(CraftingScreen.PLAYER_X, aspect);
        float top = gui.screenY(CraftingScreen.PLAYER_Y);
        float width = CraftingScreen.PLAYER_SIZE * CraftingScreen.UNIT / aspect;
        float height = CraftingScreen.PLAYER_SIZE * CraftingScreen.UNIT;
        rect(left + width * 0.5f, top - height * 0.5f, width * 0.5f, height * 0.5f,
                0.15f, 0.15f, 0.15f, 0.55f);
        rect(left + width * 0.5f, top - pixelY * 0.5f, width * 0.5f, pixelY * 0.5f,
                0.35f, 0.35f, 0.35f, 1f);
        rect(left + width * 0.5f, top - height + pixelY * 0.5f, width * 0.5f, pixelY * 0.5f,
                0.35f, 0.35f, 0.35f, 1f);
        // The player drawn from the same parts the world renderer uses: head, hair, body, two
        // arms and two legs, in GUI pixels inside the framed area.
        figure(gui, 38f, 16f, 8f, 8f, 0.78f, 0.60f, 0.45f);       // head
        figure(gui, 38f, 12.5f, 8f, 3f, 0.25f, 0.18f, 0.12f);       // hair
        figure(gui, 38f, 27f, 8f, 14f, 0.29f, 0.61f, 0.62f);         // body
        figure(gui, 33f, 27f, 2f, 14f, 0.78f, 0.60f, 0.45f);          // left arm
        figure(gui, 43f, 27f, 2f, 14f, 0.78f, 0.60f, 0.45f);          // right arm
        figure(gui, 36f, 39f, 4f, 10f, 0.25f, 0.28f, 0.55f);          // left leg
        figure(gui, 40f, 39f, 4f, 10f, 0.25f, 0.28f, 0.55f);          // right leg
    }

    /** One part of the player figure, at a GUI pixel centre and size inside the panel. */
    private void figure(CraftingScreen gui, float centreX, float centreY, float width, float height,
                        float r, float g, float b) {
        rect(gui.screenX(centreX, aspect), gui.screenY(centreY),
                width * 0.5f * CraftingScreen.UNIT / aspect,
                height * 0.5f * CraftingScreen.UNIT, r, g, b, 1f);
    }

    /** One slot of the open screen, at the reference's own position for it. */
    private void drawSlot(CraftingScreen gui, int index, ItemStack stack) {
        float cx = gui.screenX(CraftingScreen.slotX(index, gui.table) + 9f, aspect);
        float cy = gui.screenY(CraftingScreen.slotY(index, gui.table) + 9f);
        drawSlotAt(cx, cy, stack);
    }

    /** The light overlay the reference draws over the active hotbar slot. */
    private void drawSlotSelection(CraftingScreen gui, int index) {
        float cx = gui.screenX(CraftingScreen.slotX(index, gui.table) + 9f, aspect);
        float cy = gui.screenY(CraftingScreen.slotY(index, gui.table) + 9f);
        float pixelX = CraftingScreen.pixelWidth(aspect);
        float pixelY = CraftingScreen.pixelHeight();
        rect(cx, cy, CraftingScreen.itemHalfWidth(aspect) + pixelX * 3f,
                CraftingScreen.itemHalfHeight() + pixelY * 3f, 1f, 1f, 1f, 0.22f);
        rect(cx, cy, CraftingScreen.itemHalfWidth(aspect) + pixelX,
                CraftingScreen.itemHalfHeight() + pixelY, 1f, 1f, 1f, 0.22f);
    }

    /** A slot frame: #8B8B8B inside, a dark top left edge and a white bottom right one. */
    private void drawSlotAt(float cx, float cy, ItemStack stack) {
        float halfWidth = CraftingScreen.itemHalfWidth(aspect) + CraftingScreen.pixelWidth(aspect);
        float halfHeight = CraftingScreen.itemHalfHeight() + CraftingScreen.pixelHeight();
        float pixelX = CraftingScreen.pixelWidth(aspect);
        float pixelY = CraftingScreen.pixelHeight();
        rect(cx, cy, halfWidth, halfHeight, 0.545f, 0.545f, 0.545f, 1f);
        rect(cx, cy + halfHeight - pixelY * 0.5f, halfWidth, pixelY * 0.5f,
                0.215f, 0.215f, 0.215f, 1f);
        rect(cx - halfWidth + pixelX * 0.5f, cy, pixelX * 0.5f, halfHeight,
                0.215f, 0.215f, 0.215f, 1f);
        rect(cx, cy - halfHeight + pixelY * 0.5f, halfWidth, pixelY * 0.5f,
                1f, 1f, 1f, 1f);
        rect(cx + halfWidth - pixelX * 0.5f, cy, pixelX * 0.5f, halfHeight,
                1f, 1f, 1f, 1f);
        if (stack == null) return;
        int color = 0xBFBFBF;
        if (stack.item() != null && stack.item().blockId != 0) {
            color = Blocks.get(stack.item().blockId).color;
        }
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        float itemWidth = CraftingScreen.itemHalfWidth(aspect);
        float itemHeight = CraftingScreen.itemHalfHeight();
        if (stack.item() != null && stack.item().blockId != 0) {
            // A block item in its colour, with a lit top left face and a shaded bottom right one
            // so it reads as a cube rather than as a flat square.
            rect(cx, cy, itemWidth, itemHeight, r, g, b, 0.96f);
            rect(cx - itemWidth * 0.42f, cy + itemHeight * 0.42f,
                    itemWidth * 0.58f, itemHeight * 0.58f,
                    Math.min(1f, r + 0.18f), Math.min(1f, g + 0.18f), Math.min(1f, b + 0.18f),
                    0.96f);
            rect(cx + itemWidth * 0.42f, cy - itemHeight * 0.42f,
                    itemWidth * 0.58f, itemHeight * 0.58f,
                    r * 0.78f, g * 0.78f, b * 0.78f, 0.96f);
        } else {
            rect(cx, cy, itemWidth, itemHeight, r, g, b, 0.96f);
        }
        // The stack size, bottom right of the slot as the reference draws it.
        if (stack.count > 1) {
            text("" + stack.count, cx + halfWidth * 0.15f, cy - halfHeight * 0.15f,
                    0.010f, 1f, 1f, 1f, 0.95f);
        }
        // The durability bar under a damaged item, thirteen pixels long and two high.
        if (stack.item() != null && stack.item().durability > 0 && stack.damage > 0) {
            float fraction = 1f - Math.min(1f, (float) stack.damage / stack.item().durability);
            float barHalfWidth = 6.5f * CraftingScreen.UNIT / aspect;
            float barHalfHeight = 1f * CraftingScreen.UNIT;
            float barY = cy - CraftingScreen.itemHalfHeight() * 0.75f;
            rect(cx, barY, barHalfWidth, barHalfHeight, 0f, 0f, 0f, 0.85f);
            rect(cx - barHalfWidth + barHalfWidth * fraction, barY,
                    barHalfWidth * fraction, barHalfHeight,
                    1f - fraction, fraction, 0f, 1f);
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
