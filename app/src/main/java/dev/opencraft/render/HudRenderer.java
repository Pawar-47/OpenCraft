package dev.opencraft.render;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Arrays;

import dev.opencraft.entity.Player;
import dev.opencraft.item.ItemStack;
import dev.opencraft.world.Block;
import dev.opencraft.world.Blocks;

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

    public void draw(Player player, float aspect) {
        size = 0;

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

        // health (left) and hunger (right) bars
        float barWidth = 0.17f;
        float barHeight = 0.008f;
        float y = -0.80f;
        rect(-0.72f, y, barWidth, barHeight, 0.1f, 0.1f, 0.1f, 0.5f);
        rect(-0.72f - barWidth + barWidth * (player.health / Player.MAX_HEALTH),
                y, barWidth * (player.health / Player.MAX_HEALTH), barHeight,
                0.85f, 0.15f, 0.15f, 0.95f);
        rect(0.72f, y, barWidth, barHeight, 0.1f, 0.1f, 0.1f, 0.5f);
        rect(0.72f + barWidth - barWidth * (player.food / Player.MAX_FOOD),
                y, barWidth * (player.food / Player.MAX_FOOD), barHeight,
                0.85f, 0.55f, 0.15f, 0.95f);

        // flight indicator: a small blue bar under the crosshair
        if (player.flying) {
            rect(0f, -0.10f, 0.05f, 0.004f, 0.4f, 0.8f, 1f, 0.9f);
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

    private static int blockIdOf(ItemStack stack) {
        if (stack.item() == null) return 0;
        return stack.item().blockId;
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
