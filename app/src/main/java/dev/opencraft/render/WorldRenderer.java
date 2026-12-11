package dev.opencraft.render;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

import dev.opencraft.Diagnostics;
import dev.opencraft.entity.Player;
import dev.opencraft.world.Block;
import dev.opencraft.world.Blocks;
import dev.opencraft.world.Chunk;
import dev.opencraft.world.LightEngine;
import dev.opencraft.world.World;
import dev.opencraft.world.gen.Biome;

/**
 * The world renderer.
 *
 * <p>Passes, in order: procedural sky (gradient, sun, moon, stars, underwater tint), opaque
 * chunk geometry, transparent liquids, then the HUD. Chunk streaming generates and meshes on a
 * frame budget, nearest chunk first, and only meshes a chunk once its four neighbours exist so
 * a mesh never appears with holes at its border.</p>
 */
public final class WorldRenderer implements GLSurfaceView.Renderer {

    private static final int GENERATE_BUDGET = 8;
    private static final int MESH_BUDGET = 4;
    private static final int LIGHT_BUDGET = 4;
    private static final int EVICT_BUDGET = 2;
    private static final double TICK_SECONDS = 0.05;

    // Fog begins near the edge of the render distance rather than at a fixed distance, so the
    // setting is what the player sees: at 4 chunks the far terrain fades in at 60 blocks, at 32
    // chunks it is still drawn at 500. A fixed end was why the world looked 12 to 16 chunks deep
    // however many chunks were loaded. Its start is a fraction of that end, not a fixed number of
    // blocks behind it, because a fixed band covered most of a short view distance.
    //
    // All of it is off unless `/fog` turns it on: the report was that only two or three chunks
    // were visible and everything past them was fog, so no pass mixes toward the fog colour while
    // the toggle is off, the sea and the Nether included.
    private static float fogEnd(World world) {
        return Math.max(16f, world.viewChunks * 16f - 4f);
    }

    private static float fogStart(World world) {
        return Math.max(8f, fogEnd(world) * 0.8f);
    }

    // The band under water and in the Nether, used only when `/fog` turns fog on: at the
    // reference's own scale the sea floor fades out around twenty blocks instead of at the render
    // distance.
    private static final float WATER_FOG_END = 24f;
    private static final float WATER_FOG_START = 4f;

    private World world;
    private volatile World pendingWorld;
    private final Player player;

    private final float[] projection = new float[16];
    private final float[] view = new float[16];
    private final float[] mvp = new float[16];

    private final Map<Long, ChunkMeshBuilder.ChunkMeshes> meshes = new HashMap<>();

    private ShaderProgram program;
    private TextureAtlas atlas;
    private SkyRenderer sky;
    private HudRenderer hud;
    private EntityRenderer entities;

    private float aspect = 1.75f;
    private long lastFrameNanos;
    private double accumulator;
    private int frames;
    private int fpsFrames;
    private float framesPerSecond;
    private long fpsWindowNanos;
    private int meshCount;
    private int projectedViewChunks = -1;
    private int drawnChunks;
    private int drawnVertices;
    private boolean eyeInsideBlock;

    public WorldRenderer(World world, Player player) {
        this.world = world;
        this.player = player;
    }

    /** Swaps the dimension; applied on the render thread at the start of the next frame. */
    public void setWorld(World next) {
        pendingWorld = next;
    }

    private void applyPendingWorld() {
        World next = pendingWorld;
        if (next == null || next == world) return;
        pendingWorld = null;
        world = next;
        for (ChunkMeshBuilder.ChunkMeshes dropped : meshes.values()) {
            dropped.release();
        }
        meshes.clear();
        if (program != null && atlas != null) {
            primeNearbyChunks();
        }
    }

    /** Set when surface creation failed, so the activity can show it instead of a crash. */
    public static volatile String startupError;

    /** Set when the frame loop throws; the activity shows it and pauses the surface. */
    public static volatile String renderError;

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        try {
            GLES20.glClearColor(0.05f, 0.07f, 0.12f, 1f);
            GLES20.glDisable(GLES20.GL_CULL_FACE);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            // Vertex buffer names belong to the context that created them, so a new surface
            // starts with no meshes; they are rebuilt as the chunks stream in.
            meshes.clear();
            program = new ShaderProgram();
            atlas = new TextureAtlas();
            sky = new SkyRenderer();
            sky.onSurfaceCreated();
            hud = new HudRenderer();
            hud.onSurfaceCreated();
            entities = new EntityRenderer();
            entities.onSurfaceCreated();
            primeNearbyChunks();
        } catch (RuntimeException problem) {
            startupError = problem.getClass().getSimpleName() + ": " + problem.getMessage();
        }
        lastFrameNanos = System.nanoTime();
    }

    /** Puts a rebuilt chunk mesh in and frees the vertex buffer it replaces. */
    private void putMesh(long key, ChunkMeshBuilder.ChunkMeshes built) {
        ChunkMeshBuilder.ChunkMeshes previous = meshes.put(key, built);
        if (previous != null) previous.release();
    }

    /** Light and mesh the spawn chunk once, so the first frame has ground under the player. */
    private void primeNearbyChunks() {
        int centerX = ((int) Math.floor(player.x)) >> 4;
        int centerZ = ((int) Math.floor(player.z)) >> 4;
        Chunk chunk = world.getChunk(centerX, centerZ);
        if (chunk == null) return;
        LightEngine.lightChunk(chunk);
        putMesh(Chunk.key(chunk.x, chunk.z), ChunkMeshBuilder.build(world, chunk, atlas));
        chunk.dirty = false;
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        GLES20.glViewport(0, 0, width, Math.max(1, height));
        aspect = (float) width / (float) Math.max(1, height);
        sky.setAspect(aspect);
        updateProjection();
    }

    /**
     * Rebuilds the projection for the current render distance.
     *
     * <p>The far plane follows the render distance, and it used to be computed only when the
     * surface changed, so `/view` changed the fog and the chunks the renderer kept but not the
     * plane the terrain is clipped by: raising the distance either clipped nothing more or the
     * terrain still ended at the old plane.</p>
     */
    private void updateProjection() {
        projectedViewChunks = world.viewChunks;
        float far = Math.max(96f, (world.viewChunks + 2) * 16f * 1.6f);
        Matrix.perspectiveM(projection, 0, 70f, aspect, 0.2f, far);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        if (program == null || atlas == null || sky == null || hud == null || entities == null) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
            return;
        }
        if (renderError != null) {
            // The loop already failed once; keep clearing instead of repeating the failure.
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
            return;
        }
        try {
            applyPendingWorld();
            tick();
            Diagnostics.stage("stream");
            streamChunks();
            Diagnostics.stage("render");
            render();
            frames++;
            updateFrameRate();
            Diagnostics.stage("idle");
            if (Diagnostics.heartbeatDue()) {
                Diagnostics.heartbeat(stateLine());
            }
        } catch (Throwable problem) {
            // A failure here used to kill the process silently. Record it, stop the loop and let
            // the activity show the report: a wrong frame must not take the world with it.
            Diagnostics.record("render loop, frame " + frames, problem);
            java.io.StringWriter buffer = new java.io.StringWriter();
            problem.printStackTrace(new java.io.PrintWriter(buffer));
            renderError = "after " + frames + " frames: " + buffer;
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        }
    }

    /** Advances the simulation in fixed 0.05 s ticks, at most four per frame. */
    private void tick() {
        long now = System.nanoTime();
        double elapsed = (now - lastFrameNanos) / 1_000_000_000.0;
        lastFrameNanos = now;
        if (elapsed > 0.25) elapsed = 0.25;
        accumulator += elapsed;

        int ticks = 0;
        while (accumulator >= TICK_SECONDS && ticks < 4) {
            world.tick();
            player.tick(world);
            world.mobs.tick(world, player);
            world.tickPressurePlates(player);
            accumulator -= TICK_SECONDS;
            ticks++;
        }
        if (ticks == 0) {
            accumulator = Math.min(accumulator, TICK_SECONDS);
        }
    }

    /** One line for the HUD: the frame rate over the last half second and the heap in use. */
    private void updateFrameRate() {
        fpsFrames++;
        long now = System.nanoTime();
        if (fpsWindowNanos == 0) {
            fpsWindowNanos = now;
            return;
        }
        long elapsed = now - fpsWindowNanos;
        if (elapsed < 500_000_000L) return;
        framesPerSecond = fpsFrames * 1_000_000_000f / elapsed;
        fpsFrames = 0;
        fpsWindowNanos = now;
    }

    /** Frame rate and heap, so a screenshot from a phone reports how the build is doing. */
    private String performanceLine() {
        Runtime runtime = Runtime.getRuntime();
        long used = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);
        long max = runtime.maxMemory() / (1024L * 1024L);
        return "FPS " + Math.round(framesPerSecond) + " HEAP " + used + "MB OF " + max + "MB";
    }

    /**
     * One line describing the loop, for the heartbeat file.
     *
     * <p>Each chunk figure means exactly one thing, because one number was being read as all of
     * them: {@code requested} is how many chunks the current render distance asks for,
     * {@code generated} is how much terrain this level has produced since it started,
     * {@code loaded} is how many are resident, {@code meshed} is how many meshes exist and
     * {@code drawn} is how many of them went into this frame's opaque pass.</p>
     */
    private String stateLine() {
        return "frames=" + frames
                + " requested=" + requestedChunks()
                + " generated=" + world.generatedChunks
                + " loaded=" + world.loadedChunks().size()
                + " meshed=" + meshCount
                + " drawn=" + drawnChunks
                + " verts=" + drawnVertices
                + " mobs=" + world.mobs.mobs().size()
                + " items=" + world.mobs.items().size()
                + " x=" + Math.round(player.x)
                + " y=" + Math.round(player.y)
                + " z=" + Math.round(player.z)
                + " nether=" + (world.dimension == World.Dimension.NETHER);
    }

    /** How many chunks the current render distance asks for: the square of rings around the eye. */
    private int requestedChunks() {
        int side = world.viewChunks * 2 + 1;
        return side * side;
    }

    // ------------------------------------------------------------------ streaming

    private void streamChunks() {
        int centerX = ((int) Math.floor(player.x)) >> 4;
        int centerZ = ((int) Math.floor(player.z)) >> 4;

        int generateBudget = GENERATE_BUDGET;
        for (int ring = 0; ring <= world.viewChunks + 1 && generateBudget > 0; ring++) {
            for (int dx = -ring; dx <= ring && generateBudget > 0; dx++) {
                for (int dz = -ring; dz <= ring && generateBudget > 0; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    if (world.getChunk(centerX + dx, centerZ + dz) == null) {
                        world.chunk(centerX + dx, centerZ + dz);
                        generateBudget--;
                    }
                }
            }
        }

        // The chunk the player stands in is served first, so the ground under the camera is
        // never missing while the rest of the ring fills in.
        Chunk standing = world.getChunk(centerX, centerZ);
        if (standing != null) {
            if (!standing.lit) {
                LightEngine.lightChunk(standing);
            }
            long standingKey = Chunk.key(centerX, centerZ);
            if (meshes.get(standingKey) == null || standing.dirty) {
                putMesh(standingKey, ChunkMeshBuilder.build(world, standing, atlas));
                standing.dirty = false;
            }
        }

        int meshBudget = MESH_BUDGET;
        int lightBudget = LIGHT_BUDGET;
        for (int ring = 0; ring <= world.viewChunks && (meshBudget > 0 || lightBudget > 0); ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    Chunk chunk = world.getChunk(centerX + dx, centerZ + dz);
                    if (chunk == null) continue;

                    if (!chunk.lit || chunk.lightDirty) {
                        if (lightBudget <= 0) continue;
                        LightEngine.lightChunk(chunk);
                        chunk.dirty = true;
                        lightBudget--;
                        continue;
                    }
                    if (meshBudget <= 0) continue;
                    if (world.getChunk(chunk.x - 1, chunk.z) == null
                            || world.getChunk(chunk.x + 1, chunk.z) == null
                            || world.getChunk(chunk.x, chunk.z - 1) == null
                            || world.getChunk(chunk.x, chunk.z + 1) == null) {
                        continue;
                    }
                    long key = Chunk.key(chunk.x, chunk.z);
                    if (meshes.get(key) == null || chunk.dirty) {
                        putMesh(key, ChunkMeshBuilder.build(world, chunk, atlas));
                        chunk.dirty = false;
                        meshBudget--;
                    }
                }
            }
        }

        Iterator<Map.Entry<Long, ChunkMeshBuilder.ChunkMeshes>> iterator = meshes.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Long, ChunkMeshBuilder.ChunkMeshes> entry = iterator.next();
            int cx = Chunk.keyX(entry.getKey());
            int cz = Chunk.keyZ(entry.getKey());
            if (Math.abs(cx - centerX) > world.viewChunks + 1
                    || Math.abs(cz - centerZ) > world.viewChunks + 1) {
                entry.getValue().release();
                iterator.remove();
            }
        }
        meshCount = meshes.size();

        // Chunks far behind the player are written to disk and dropped. Without this the chunk
        // map grows for as long as the player walks, and a chunk costs about half a megabyte.
        world.trimChunks(centerX, centerZ, world.viewChunks + 2, EVICT_BUDGET);
    }

    // ------------------------------------------------------------------ render

    private void render() {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        // /view and a dimension change both move the render distance, and the far plane follows
        // it, so it is rebuilt here rather than only when the surface changes.
        if (projectedViewChunks != world.viewChunks) updateProjection();

        // Interpolate between the previous and the current simulation state for rendering only.
        // Without this the camera holds one 20 Hz position for several 60 Hz frames and then
        // jumps, which reads as stepping even when the frame rate is stable.
        float alpha = (float) Math.max(0.0, Math.min(1.0, accumulator / TICK_SECONDS));
        double eyeOffset = player.eyeOffset();
        double eyeX = player.prevX + (player.x - player.prevX) * alpha;
        double eyeY = player.prevY + (player.y - player.prevY) * alpha + eyeOffset;
        double eyeZ = player.prevZ + (player.z - player.prevZ) * alpha;
        float yaw = lerpAngle(player.prevYaw, player.yaw, alpha);
        float pitch = player.prevPitch + (player.pitch - player.prevPitch) * alpha;

        int eyeBlockX = (int) Math.floor(eyeX);
        int eyeBlockY = (int) Math.floor(eyeY);
        int eyeBlockZ = (int) Math.floor(eyeZ);
        Block eyeBlock = Blocks.get(world.getBlockId(eyeBlockX, eyeBlockY, eyeBlockZ));
        boolean underwater = eyeBlock == Blocks.WATER;
        eyeInsideBlock = eyeBlock.solid;

        Biome biome = world.generator().biomeAt((int) Math.floor(eyeX), (int) Math.floor(eyeZ));
        double timeOfDay = world.timeOfDay();
        float sunHeight = (float) Math.sin(timeOfDay * Math.PI * 2.0);
        float daylight = 0.2f + 0.8f * clamp01((sunHeight + 0.18f) / 0.34f);
        if (underwater) daylight *= 0.72f;

        // The Nether has no sky: reuse the submerged sky path with a lava haze so no sun,
        // moon or stars are drawn there.
        boolean nether = world.dimension == World.Dimension.NETHER;
        if (nether) {
            sky.draw(timeOfDay, yaw, pitch, true, 0x7A1E0C);
        } else {
            sky.draw(timeOfDay, yaw, pitch, underwater, biome.waterTint);
        }

        Matrix.setIdentityM(view, 0);
        // setLookAtM from the same forward vector the movement and the sky use. The previous
        // version rotated the view by +yaw and +pitch, which is the opposite sign to the
        // movement and sky basis: the world rendered rotated 180 degrees and upside down, so the
        // controls appeared inverted.
        double cosPitch = Math.cos(Math.toRadians(pitch));
        double forwardX = -Math.sin(Math.toRadians(yaw)) * cosPitch;
        double forwardY = Math.sin(Math.toRadians(pitch));
        double forwardZ = -Math.cos(Math.toRadians(yaw)) * cosPitch;
        Matrix.setLookAtM(view, 0,
                (float) eyeX, (float) eyeY, (float) eyeZ,
                (float) (eyeX + forwardX), (float) (eyeY + forwardY), (float) (eyeZ + forwardZ),
                0f, 1f, 0f);
        Matrix.multiplyMM(mvp, 0, projection, 0, view, 0);

        float fogRed;
        float fogGreen;
        float fogBlue;
        float fogStart = fogStart(world);
        float fogEnd = fogEnd(world);
        if (nether) {
            fogRed = 0.30f;
            fogGreen = 0.09f;
            fogBlue = 0.05f;
            fogStart = 8f;
            fogEnd = 28f;
        } else if (underwater) {
            int tint = biome.waterTint;
            fogRed = ((tint >> 16) & 0xFF) / 255f * 0.18f;
            fogGreen = ((tint >> 8) & 0xFF) / 255f * 0.24f;
            fogBlue = (tint & 0xFF) / 255f * 0.36f;
            // Under water the view is short whatever the render distance is set to, so the band
            // is the reference's own water fog: the sea floor fades out within about twenty
            // blocks. It used to be the terrain band, so the bottom stayed sharp to the edge of
            // the view and the depth that the fog exists to suggest was gone.
            fogStart = WATER_FOG_START;
            fogEnd = WATER_FOG_END;
        } else {
            float[] horizon = sky.fogColor();
            fogRed = horizon[0];
            fogGreen = horizon[1];
            fogBlue = horizon[2];
        }

        program.use();
        program.setMvp(mvp);
        program.setCamera((float) eyeX, (float) eyeY, (float) eyeZ);
        program.setDayLight(daylight);
        // Fog is off unless `/fog` turns it on, for every pass. The report was that only two or
        // three chunks were visible and everything beyond them was fog, and while the water and
        // the Nether haze forced fog on they faded out even with the toggle off. With fog off the
        // fragment shader is handed a band a thousand blocks away, so nothing mixes toward the
        // fog colour and the terrain ends at the render distance itself.
        boolean fogOn = world.fog;
        program.setFog(fogRed, fogGreen, fogBlue,
                fogOn ? fogStart : 900f, fogOn ? fogEnd : 1000f);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlas.textureId());
        GLES20.glUniform1i(program.uTex, 0);

        GLES20.glDisable(GLES20.GL_BLEND);
        GLES20.glDepthMask(true);
        program.setAlpha(1f, 0.5f);
        int vertices = 0;
        int submitted = 0;
        for (ChunkMeshBuilder.ChunkMeshes chunkMeshes : meshes.values()) {
            chunkMeshes.opaque.draw(program);
            vertices += chunkMeshes.opaque.vertexCount;
            submitted++;
        }
        drawnVertices = vertices;
        drawnChunks = submitted;

        if (world.probe) {
            // A magenta cube 2.5 blocks in front of the camera. It shares the world program,
            // the atlas and the matrix with the terrain, so it separates "the world pass is
            // broken" from "the chunk geometry is missing". It reuses the same forward vector as
            // the view, which is the whole point: it shows where the camera really points.
            entities.drawProbe(program, atlas,
                    eyeX + forwardX * 2.5,
                    eyeY + forwardY * 2.5 - 0.5,
                    eyeZ + forwardZ * 2.5);
        }

        entities.draw(world, program, atlas);

        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        GLES20.glDepthMask(false);
        program.setAlpha(0.72f, 0.05f);
        for (ChunkMeshBuilder.ChunkMeshes chunkMeshes : meshes.values()) {
            chunkMeshes.liquid.draw(program);
        }
        GLES20.glDepthMask(true);
        GLES20.glDisable(GLES20.GL_BLEND);

        hud.draw(player, world, aspect, meshCount, drawnVertices, eyeInsideBlock,
                underwater, biome.waterTint, performanceLine());
    }

    private static float clamp01(float value) {
        return value < 0f ? 0f : value > 1f ? 1f : value;
    }

    /** Interpolates an angle along the shortest arc, so 350 to 10 degrees passes through 0. */
    private static float lerpAngle(float from, float to, float alpha) {
        float difference = ((to - from) % 360f + 540f) % 360f - 180f;
        return from + difference * alpha;
    }

    /** Diagnostics for the debug overlay: drawn chunks, simulated frames, tick clock. */
    public String stats() {
        return "meshes=" + meshCount + " frames=" + frames
                + " x=" + Math.round(player.x) + " y=" + Math.round(player.y) + " z=" + Math.round(player.z)
                + " biome=" + world.generator().biomeAt((int) Math.floor(player.x),
                (int) Math.floor(player.z)).key
                + " day=" + String.format(java.util.Locale.US, "%.2f", world.timeOfDay());
    }

    /** Number of chunk meshes currently drawn, for the HUD. */
    public int meshCount() {
        return meshCount;
    }

    /** Number of opaque vertices submitted this frame, for the HUD. */
    public int drawnVertices() {
        return drawnVertices;
    }

    /** True when the camera is inside a solid block, for the HUD. */
    public boolean eyeInsideBlock() {
        return eyeInsideBlock;
    }
}
