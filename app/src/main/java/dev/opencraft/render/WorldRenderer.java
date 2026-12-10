package dev.opencraft.render;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

import dev.opencraft.entity.Player;
import dev.opencraft.world.Chunk;
import dev.opencraft.world.World;

/**
 * The world renderer: fixed 20 tick simulation, chunk streaming, chunk meshing and the draw
 * pass. The render thread owns every GL object; the activity only writes player input fields.
 */
public final class WorldRenderer implements GLSurfaceView.Renderer {

    private static final int VIEW_CHUNKS = 3;
    private static final int GENERATE_BUDGET = 4;
    private static final int MESH_BUDGET = 2;
    private static final double TICK_SECONDS = 0.05;

    private final World world;
    private final Player player;

    private final float[] projection = new float[16];
    private final float[] view = new float[16];
    private final float[] mvp = new float[16];

    private final Map<Long, ChunkMeshBuilder.Mesh> meshes = new HashMap<>();

    private ShaderProgram program;
    private TextureAtlas atlas;

    private long lastFrameNanos;
    private double accumulator;
    private int frames;
    private int meshCount;

    public WorldRenderer(World world, Player player) {
        this.world = world;
        this.player = player;
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0.55f, 0.72f, 0.94f, 1f);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        program = new ShaderProgram();
        atlas = new TextureAtlas();
        lastFrameNanos = System.nanoTime();
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        GLES20.glViewport(0, 0, width, Math.max(1, height));
        float aspect = (float) width / (float) Math.max(1, height);
        Matrix.perspectiveM(projection, 0, 70f, aspect, 0.1f, 400f);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        long now = System.nanoTime();
        double elapsed = (now - lastFrameNanos) / 1_000_000_000.0;
        lastFrameNanos = now;
        if (elapsed > 0.25) elapsed = 0.25;
        accumulator += elapsed;

        int ticks = 0;
        while (accumulator >= TICK_SECONDS && ticks < 8) {
            world.tick();
            player.tick(world);
            accumulator -= TICK_SECONDS;
            ticks++;
        }

        streamChunks();
        render();
        frames++;
    }

    private void streamChunks() {
        int centerX = ((int) Math.floor(player.x)) >> 4;
        int centerZ = ((int) Math.floor(player.z)) >> 4;

        int generateBudget = GENERATE_BUDGET;
        for (int dx = -VIEW_CHUNKS - 1; dx <= VIEW_CHUNKS + 1; dx++) {
            for (int dz = -VIEW_CHUNKS - 1; dz <= VIEW_CHUNKS + 1; dz++) {
                if (world.getChunk(centerX + dx, centerZ + dz) == null && generateBudget > 0) {
                    world.chunk(centerX + dx, centerZ + dz);
                    generateBudget--;
                }
            }
        }

        int meshBudget = MESH_BUDGET;
        for (int dx = -VIEW_CHUNKS; dx <= VIEW_CHUNKS; dx++) {
            for (int dz = -VIEW_CHUNKS; dz <= VIEW_CHUNKS; dz++) {
                if (meshBudget <= 0) break;
                Chunk chunk = world.getChunk(centerX + dx, centerZ + dz);
                if (chunk == null) continue;
                long key = Chunk.key(chunk.x, chunk.z);
                ChunkMeshBuilder.Mesh mesh = meshes.get(key);
                if (mesh == null || chunk.dirty) {
                    meshes.put(key, ChunkMeshBuilder.build(world, chunk, atlas));
                    chunk.dirty = false;
                    meshBudget--;
                }
            }
        }

        Iterator<Map.Entry<Long, ChunkMeshBuilder.Mesh>> iterator = meshes.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Long, ChunkMeshBuilder.Mesh> entry = iterator.next();
            int cx = Chunk.keyX(entry.getKey());
            int cz = Chunk.keyZ(entry.getKey());
            if (Math.abs(cx - centerX) > VIEW_CHUNKS + 1 || Math.abs(cz - centerZ) > VIEW_CHUNKS + 1) {
                iterator.remove();
            }
        }
        meshCount = meshes.size();
    }

    private void render() {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);

        double eyeX = player.eyeX();
        double eyeY = player.eyeY();
        double eyeZ = player.eyeZ();

        Matrix.setIdentityM(view, 0);
        Matrix.rotateM(view, 0, player.yaw, 0f, 1f, 0f);
        Matrix.rotateM(view, 0, player.pitch, 1f, 0f, 0f);
        Matrix.translateM(view, 0, (float) -eyeX, (float) -eyeY, (float) -eyeZ);
        Matrix.multiplyMM(mvp, 0, projection, 0, view, 0);

        program.use();
        program.setMvp(mvp);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlas.textureId());
        GLES20.glUniform1i(program.uTex, 0);

        for (ChunkMeshBuilder.Mesh mesh : meshes.values()) {
            mesh.draw(program);
        }
    }

    /** Diagnostics for the debug overlay: drawn chunks, simulated frames, tick clock. */
    public String stats() {
        return "chunks=" + meshCount + " frames=" + frames
                + " x=" + Math.round(player.x) + " y=" + Math.round(player.y) + " z=" + Math.round(player.z)
                + " yaw=" + Math.round(player.yaw) + " pitch=" + Math.round(player.pitch);
    }
}
