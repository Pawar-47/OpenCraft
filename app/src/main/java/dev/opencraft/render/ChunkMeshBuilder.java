package dev.opencraft.render;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Arrays;

import dev.opencraft.world.Block;
import dev.opencraft.world.BlockGeometry;
import dev.opencraft.world.BlockShape;
import dev.opencraft.world.Blocks;
import dev.opencraft.world.Chunk;
import dev.opencraft.world.World;
import dev.opencraft.world.gen.Biome;

/**
 * Turns a chunk into two meshes: the opaque one and the transparent liquid one.
 *
 * <p>Every vertex carries the sky light and block light of the cell the face looks into, so the
 * shader can combine them with the time of day: a torch stays warm at night, a cave stays dark,
 * and the surface follows the sun. Biome tint is sampled on a 4x4 grid per chunk.</p>
 *
 * <p>Neighbour blocks and light use the chunk's own arrays plus the four adjacent chunks, not a
 * hash map lookup per face, and nothing here generates terrain.</p>
 */
public final class ChunkMeshBuilder {

    // position 3, uv 2, sky light 1, block light 1, tint 3
    private static final int FLOATS_PER_VERTEX = 10;
    private static final int STRIDE_BYTES = FLOATS_PER_VERTEX * 4;

    private static final float SHADE_TOP = 1.0f;
    private static final float SHADE_BOTTOM = 0.55f;
    private static final float SHADE_SIDE_Z = 0.86f;
    private static final float SHADE_SIDE_X = 0.74f;

    private static final int WHITE = 0xFFFFFF;

    /** One reusable upload buffer, grown to the largest mesh built so far. */
    private static ByteBuffer staging;

    /**
     * One uploaded mesh, held in a vertex buffer object.
     *
     * <p>It used to be a client-side direct {@code FloatBuffer} per mesh, which meant every mesh
     * lived twice: once as a native buffer and once again inside the driver. With a chunk mesh of
     * a few megabytes that duplication was the largest single allocation in the process. The
     * upload now copies through one shared staging buffer and the driver owns the only copy.</p>
     */
    public static final class Mesh {
        private final int bufferId;
        public final int vertexCount;

        Mesh(int bufferId, int vertexCount) {
            this.bufferId = bufferId;
            this.vertexCount = vertexCount;
        }

        public boolean isEmpty() {
            return vertexCount == 0;
        }

        public void draw(ShaderProgram program) {
            if (vertexCount == 0) return;
            // glVertexAttribPointer only describes an attribute; the array must also be
            // enabled or the draw reads nothing. The sky and HUD enable their own arrays,
            // which is why they rendered while the world did not.
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, bufferId);
            GLES20.glVertexAttribPointer(program.aPos, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 0);
            GLES20.glVertexAttribPointer(program.aUv, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, 3 * 4);
            GLES20.glVertexAttribPointer(program.aSky, 1, GLES20.GL_FLOAT, false, STRIDE_BYTES, 5 * 4);
            GLES20.glVertexAttribPointer(program.aBlock, 1, GLES20.GL_FLOAT, false, STRIDE_BYTES, 6 * 4);
            GLES20.glVertexAttribPointer(program.aTint, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 7 * 4);

            GLES20.glEnableVertexAttribArray(program.aPos);
            GLES20.glEnableVertexAttribArray(program.aUv);
            GLES20.glEnableVertexAttribArray(program.aSky);
            GLES20.glEnableVertexAttribArray(program.aBlock);
            GLES20.glEnableVertexAttribArray(program.aTint);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount);
            GLES20.glDisableVertexAttribArray(program.aPos);
            GLES20.glDisableVertexAttribArray(program.aUv);
            GLES20.glDisableVertexAttribArray(program.aSky);
            GLES20.glDisableVertexAttribArray(program.aBlock);
            GLES20.glDisableVertexAttribArray(program.aTint);
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
        }

        /** Frees the vertex buffer. Called when a mesh is rebuilt or its chunk is dropped. */
        public void release() {
            if (bufferId == 0) return;
            GLES20.glDeleteBuffers(1, new int[]{bufferId}, 0);
        }
    }

    /** The pair of meshes that make up one chunk. */
    public static final class ChunkMeshes {
        public final Mesh opaque;
        public final Mesh liquid;

        ChunkMeshes(Mesh opaque, Mesh liquid) {
            this.opaque = opaque;
            this.liquid = liquid;
        }

        public boolean isEmpty() {
            return opaque.isEmpty() && liquid.isEmpty();
        }

        /** Frees both vertex buffers. */
        public void release() {
            opaque.release();
            liquid.release();
        }
    }

    private static final class Sink {
        private float[] data = new float[16384];
        private int size;

        void vertex(float x, float y, float z, float u, float v,
                    float sky, float block, float tr, float tg, float tb) {
            if (size + FLOATS_PER_VERTEX > data.length) {
                data = Arrays.copyOf(data, data.length * 2);
            }
            data[size++] = x;
            data[size++] = y;
            data[size++] = z;
            data[size++] = u;
            data[size++] = v;
            data[size++] = sky;
            data[size++] = block;
            data[size++] = tr;
            data[size++] = tg;
            data[size++] = tb;
        }

        /** Uploads the vertices into a vertex buffer and returns the mesh that draws them. */
        Mesh toMesh() {
            int vertexCount = size / FLOATS_PER_VERTEX;
            if (vertexCount == 0) return new Mesh(0, 0);
            int bytes = size * 4;
            if (staging == null || staging.capacity() < bytes) {
                staging = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder());
            }
            staging.clear();
            FloatBuffer floats = staging.asFloatBuffer();
            floats.put(data, 0, size);
            floats.position(0);

            int[] name = new int[1];
            GLES20.glGenBuffers(1, name, 0);
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, name[0]);
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, bytes, floats, GLES20.GL_STATIC_DRAW);
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
            return new Mesh(name[0], vertexCount);
        }
    }

    private ChunkMeshBuilder() {
    }

    public static ChunkMeshes build(World world, Chunk chunk, TextureAtlas atlas) {
        Sink opaque = new Sink();
        Sink liquid = new Sink();

        int baseX = chunk.x << 4;
        int baseZ = chunk.z << 4;
        Chunk north = world.getChunk(chunk.x, chunk.z - 1);
        Chunk south = world.getChunk(chunk.x, chunk.z + 1);
        Chunk west = world.getChunk(chunk.x - 1, chunk.z);
        Chunk east = world.getChunk(chunk.x + 1, chunk.z);

        // Three biome tints, sampled one per 4x4 cell: grass gets its own grass colour, leaves
        // the foliage colour, water the water colour. Grass used to be handed the foliage tint on
        // top of an already green texture, which is what made it dark and olive.
        int[] grassTint = new int[16];
        int[] foliageTint = new int[16];
        int[] waterTint = new int[16];
        for (int gx = 0; gx < 4; gx++) {
            for (int gz = 0; gz < 4; gz++) {
                Biome biome = world.generator().biomeAt(baseX + gx * 4 + 2, baseZ + gz * 4 + 2);
                grassTint[gx * 4 + gz] = biome.grassTint;
                foliageTint[gx * 4 + gz] = biome.foliageTint;
                waterTint[gx * 4 + gz] = biome.waterTint;
            }
        }

        for (int section = 0; section < Chunk.SECTIONS; section++) {
            if (chunk.isSectionEmpty(section)) continue;
            int from = Chunk.MIN_Y + section * 16;
            for (int y = from; y < from + 16; y++) {
                for (int lx = 0; lx < 16; lx++) {
                    int worldX = baseX + lx;
                    for (int lz = 0; lz < 16; lz++) {
                        int id = chunk.getBlockId(lx, y, lz);
                        if (id == 0) continue;
                        Block block = Blocks.get(id);
                        float u0 = atlas.u0(block);
                        float u1 = atlas.u1(block);
                        float v0 = atlas.v0(block);
                        float v1 = atlas.v1(block);
                        int column = (lx / 4) * 4 + (lz / 4);
                        int tint = tintOf(block, grassTint[column], foliageTint[column],
                                waterTint[column]);

                        if (block.plant) {
                            emitCross(opaque, chunk, north, south, west, east,
                                    lx, y, lz, worldX, baseZ + lz, u0, v0, u1, v1, tint);
                        } else if (block.liquid) {
                            emitLiquid(liquid, chunk, north, south, west, east, block,
                                    lx, y, lz, worldX, baseZ + lz, u0, v0, u1, v1, tint);
                        } else if (block.shape != BlockShape.CUBE) {
                            emitShape(opaque, chunk, block, lx, y, lz, worldX, baseZ + lz,
                                    u0, v0, u1, v1, tint);
                        } else if (block.solid) {
                            emitCube(opaque, chunk, north, south, west, east, block,
                                    lx, y, lz, worldX, baseZ + lz, u0, v0, u1, v1, tint);
                        }
                    }
                }
            }
        }

        return new ChunkMeshes(opaque.toMesh(), liquid.toMesh());
    }

    /**
     * The biome tint a block takes: grass and grass plants the grass colour, leaves the foliage
     * colour, water the water colour and everything else none. Flowers and crops used to be handed
     * the green tint as well, which turned a poppy brown-olive.
     */
    private static int tintOf(Block block, int grassTint, int foliageTint, int waterTint) {
        if (block == Blocks.GRASS_BLOCK || block.style == TextureStyle.PLANT) {
            return grassTint;
        }
        if (block.style == TextureStyle.LEAVES) {
            return foliageTint;
        }
        if (block == Blocks.WATER) {
            return waterTint;
        }
        return WHITE;
    }

    private static int blockAt(Chunk self, Chunk north, Chunk south, Chunk west, Chunk east,
                               int lx, int y, int lz) {
        if (lz < 0) return north == null ? 0 : north.getBlockId(lx, y, lz + 16);
        if (lz > 15) return south == null ? 0 : south.getBlockId(lx, y, lz - 16);
        if (lx < 0) return west == null ? 0 : west.getBlockId(lx + 16, y, lz);
        if (lx > 15) return east == null ? 0 : east.getBlockId(lx - 16, y, lz);
        return self.getBlockId(lx, y, lz);
    }

    private static int skyAt(Chunk self, Chunk north, Chunk south, Chunk west, Chunk east,
                             int lx, int y, int lz) {
        if (!Chunk.contains(y)) return y >= Chunk.MAX_Y ? 15 : 0;
        if (lz < 0) return north == null ? 15 : north.getSkyLight(lx, y, lz + 16);
        if (lz > 15) return south == null ? 15 : south.getSkyLight(lx, y, lz - 16);
        if (lx < 0) return west == null ? 15 : west.getSkyLight(lx + 16, y, lz);
        if (lx > 15) return east == null ? 15 : east.getSkyLight(lx - 16, y, lz);
        return self.getSkyLight(lx, y, lz);
    }

    private static int blockLightAt(Chunk self, Chunk north, Chunk south, Chunk west, Chunk east,
                                    int lx, int y, int lz) {
        if (!Chunk.contains(y)) return 0;
        if (lz < 0) return north == null ? 0 : north.getBlockLight(lx, y, lz + 16);
        if (lz > 15) return south == null ? 0 : south.getBlockLight(lx, y, lz - 16);
        if (lx < 0) return west == null ? 0 : west.getBlockLight(lx + 16, y, lz);
        if (lx > 15) return east == null ? 0 : east.getBlockLight(lx - 16, y, lz);
        return self.getBlockLight(lx, y, lz);
    }

    /**
     * Whether the face toward this neighbour is hidden.
     *
     * <p>An opaque neighbour hides it. So does the same leaves block: the reference draws no
     * leaf face against leaf of the same kind, and a forest drawn face against face carries
     * twice the triangles of one whose canopies are solid.</p>
     */
    private static boolean skipsFace(Chunk self, Chunk north, Chunk south, Chunk west, Chunk east,
                                     Block block, int lx, int y, int lz) {
        Block neighbour = Blocks.get(blockAt(self, north, south, west, east, lx, y, lz));
        if (neighbour.opaque) return true;
        return block.style == TextureStyle.LEAVES && neighbour.id == block.id;
    }

    private static void emitCube(Sink out, Chunk self, Chunk north, Chunk south, Chunk west,
                                 Chunk east, Block block, int lx, int y, int lz, int x, int z,
                                 float u0, float v0, float u1, float v1, int tint) {
        float x0 = x;
        float x1 = x + 1f;
        float y0 = y;
        float y1 = y + 1f;
        float z0 = z;
        float z1 = z + 1f;

        if (!skipsFace(self, north, south, west, east, block, lx, y + 1, lz)) {
            face(out, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, u0, v0, u1, v1,
                    tint, SHADE_TOP, skyAt(self, north, south, west, east, lx, y + 1, lz),
                    blockLightAt(self, north, south, west, east, lx, y + 1, lz));
        }
        if (!skipsFace(self, north, south, west, east, block, lx, y - 1, lz)) {
            face(out, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, u0, v0, u1, v1,
                    tint, SHADE_BOTTOM, skyAt(self, north, south, west, east, lx, y - 1, lz),
                    blockLightAt(self, north, south, west, east, lx, y - 1, lz));
        }
        if (!skipsFace(self, north, south, west, east, block, lx, y, lz - 1)) {
            face(out, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, u0, v0, u1, v1,
                    tint, SHADE_SIDE_Z, skyAt(self, north, south, west, east, lx, y, lz - 1),
                    blockLightAt(self, north, south, west, east, lx, y, lz - 1));
        }
        if (!skipsFace(self, north, south, west, east, block, lx, y, lz + 1)) {
            face(out, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, u0, v0, u1, v1,
                    tint, SHADE_SIDE_Z, skyAt(self, north, south, west, east, lx, y, lz + 1),
                    blockLightAt(self, north, south, west, east, lx, y, lz + 1));
        }
        if (!skipsFace(self, north, south, west, east, block, lx - 1, y, lz)) {
            face(out, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, u0, v0, u1, v1,
                    tint, SHADE_SIDE_X, skyAt(self, north, south, west, east, lx - 1, y, lz),
                    blockLightAt(self, north, south, west, east, lx - 1, y, lz));
        }
        if (!skipsFace(self, north, south, west, east, block, lx + 1, y, lz)) {
            face(out, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, u0, v0, u1, v1,
                    tint, SHADE_SIDE_X, skyAt(self, north, south, west, east, lx + 1, y, lz),
                    blockLightAt(self, north, south, west, east, lx + 1, y, lz));
        }
    }

    private static void emitLiquid(Sink out, Chunk self, Chunk north, Chunk south, Chunk west,
                                   Chunk east, Block block, int lx, int y, int lz, int x, int z,
                                   float u0, float v0, float u1, float v1, int tint) {
        boolean aboveLiquid = blockAt(self, north, south, west, east, lx, y + 1, lz) == block.id;
        int sky = skyAt(self, north, south, west, east, lx, y + 1, lz);
        int light = blockLightAt(self, north, south, west, east, lx, y + 1, lz);
        float surface = aboveLiquid ? y + 1f : y + 0.88f;
        if (!aboveLiquid) {
            face(out, x, surface, z + 1, x + 1, surface, z + 1, x + 1, surface, z, x, surface, z,
                    u0, v0, u1, v1, tint, SHADE_TOP, sky, light);
        }
        if (blockAt(self, north, south, west, east, lx, y, lz - 1) != block.id) {
            face(out, x, y, z, x, surface, z, x + 1, surface, z, x + 1, y, z,
                    u0, v0, u1, v1, tint, SHADE_SIDE_Z, sky, light);
        }
        if (blockAt(self, north, south, west, east, lx, y, lz + 1) != block.id) {
            face(out, x + 1, y, z + 1, x + 1, surface, z + 1, x, surface, z + 1, x, y, z + 1,
                    u0, v0, u1, v1, tint, SHADE_SIDE_Z, sky, light);
        }
        if (blockAt(self, north, south, west, east, lx - 1, y, lz) != block.id) {
            face(out, x, y, z + 1, x, surface, z + 1, x, surface, z, x, y, z,
                    u0, v0, u1, v1, tint, SHADE_SIDE_X, sky, light);
        }
        if (blockAt(self, north, south, west, east, lx + 1, y, lz) != block.id) {
            face(out, x + 1, y, z, x + 1, surface, z, x + 1, surface, z + 1, x + 1, y, z + 1,
                    u0, v0, u1, v1, tint, SHADE_SIDE_X, sky, light);
        }
    }

    /**
     * Geometry for the shapes that are not a plain cube: slabs, stairs, fences, walls and panes are
     * built here, and every family the geometry table measures (doors, trapdoors, gates, buttons,
     * plates, beds and banners) is drawn from its boxes.
     */
    private static void emitShape(Sink out, Chunk chunk, Block block, int lx, int y, int lz,
                                  int x, int z, float u0, float v0, float u1, float v1, int tint) {
        int sky = chunk.getSkyLight(lx, y, lz);
        int light = chunk.getBlockLight(lx, y, lz);
        int meta = chunk.getMeta(lx, y, lz);

        switch (block.shape) {
            case SLAB: {
                boolean top = (meta & 1) == 1;
                float bottom = top ? y + 0.5f : y;
                float topY = top ? y + 1f : y + 0.5f;
                box(out, x, bottom, z, x + 1, topY, z + 1, u0, v0, u1, v1, tint, sky, light);
                break;
            }
            case STAIRS: {
                box(out, x, y, z, x + 1, y + 0.5f, z + 1, u0, v0, u1, v1, tint, sky, light);
                int facing = meta & 3;
                if (facing == 0) {
                    box(out, x, y + 0.5f, z + 0.5f, x + 1, y + 1, z + 1, u0, v0, u1, v1, tint, sky, light);
                } else if (facing == 1) {
                    box(out, x + 0.5f, y + 0.5f, z, x + 1, y + 1, z + 1, u0, v0, u1, v1, tint, sky, light);
                } else if (facing == 2) {
                    box(out, x, y + 0.5f, z, x + 1, y + 1, z + 0.5f, u0, v0, u1, v1, tint, sky, light);
                } else {
                    box(out, x, y + 0.5f, z, x + 0.5f, y + 1, z + 1, u0, v0, u1, v1, tint, sky, light);
                }
                break;
            }
            case FENCE: {
                box(out, x + 0.375f, y, z + 0.375f, x + 0.625f, y + 1f, z + 0.625f,
                        u0, v0, u1, v1, tint, sky, light);
                float railBottom = y + 0.35f;
                float railTop = y + 0.95f;
                if (Blocks.get(chunk.getBlockId(lx + 1, y, lz)).solid) {
                    box(out, x + 0.625f, railBottom, z + 0.45f, x + 1f, railTop, z + 0.55f,
                            u0, v0, u1, v1, tint, sky, light);
                }
                if (Blocks.get(chunk.getBlockId(lx - 1, y, lz)).solid) {
                    box(out, x, railBottom, z + 0.45f, x + 0.375f, railTop, z + 0.55f,
                            u0, v0, u1, v1, tint, sky, light);
                }
                if (Blocks.get(chunk.getBlockId(lx, y, lz + 1)).solid) {
                    box(out, x + 0.45f, railBottom, z + 0.625f, x + 0.55f, railTop, z + 1f,
                            u0, v0, u1, v1, tint, sky, light);
                }
                if (Blocks.get(chunk.getBlockId(lx, y, lz - 1)).solid) {
                    box(out, x + 0.45f, railBottom, z, x + 0.55f, railTop, z + 0.375f,
                            u0, v0, u1, v1, tint, sky, light);
                }
                break;
            }
            case BARS: {
                // The measured bars model: a two pixel post in the middle and a two pixel arm
                // running to each side that has a block to connect to, all of it full height.
                box(out, x + 0.4375f, y, z + 0.4375f, x + 0.5625f, y + 1f, z + 0.5625f,
                        u0, v0, u1, v1, tint, sky, light);
                if (barsConnects(chunk, lx + 1, y, lz)) {
                    box(out, x + 0.5625f, y, z + 0.4375f, x + 1f, y + 1f, z + 0.5625f,
                            u0, v0, u1, v1, tint, sky, light);
                }
                if (barsConnects(chunk, lx - 1, y, lz)) {
                    box(out, x, y, z + 0.4375f, x + 0.4375f, y + 1f, z + 0.5625f,
                            u0, v0, u1, v1, tint, sky, light);
                }
                if (barsConnects(chunk, lx, y, lz + 1)) {
                    box(out, x + 0.4375f, y, z + 0.5625f, x + 0.5625f, y + 1f, z + 1f,
                            u0, v0, u1, v1, tint, sky, light);
                }
                if (barsConnects(chunk, lx, y, lz - 1)) {
                    box(out, x + 0.4375f, y, z, x + 0.5625f, y + 1f, z + 0.4375f,
                            u0, v0, u1, v1, tint, sky, light);
                }
                break;
            }
            case WALL: {
                box(out, x + 0.25f, y, z + 0.25f, x + 0.75f, y + 1f, z + 0.75f,
                        u0, v0, u1, v1, tint, sky, light);
                if (Blocks.get(chunk.getBlockId(lx + 1, y, lz)).solid) {
                    box(out, x + 0.75f, y, z + 0.35f, x + 1f, y + 1f, z + 0.65f,
                            u0, v0, u1, v1, tint, sky, light);
                }
                if (Blocks.get(chunk.getBlockId(lx - 1, y, lz)).solid) {
                    box(out, x, y, z + 0.35f, x + 0.25f, y + 1f, z + 0.65f,
                            u0, v0, u1, v1, tint, sky, light);
                }
                if (Blocks.get(chunk.getBlockId(lx, y, lz + 1)).solid) {
                    box(out, x + 0.35f, y, z + 0.75f, x + 0.65f, y + 1f, z + 1f,
                            u0, v0, u1, v1, tint, sky, light);
                }
                if (Blocks.get(chunk.getBlockId(lx, y, lz - 1)).solid) {
                    box(out, x + 0.35f, y, z, x + 0.65f, y + 1f, z + 0.25f,
                            u0, v0, u1, v1, tint, sky, light);
                }
                break;
            }
            case PANE: {
                box(out, x + 0.4375f, y, z, x + 0.5625f, y + 1f, z + 1f,
                        u0, v0, u1, v1, tint, sky, light);
                box(out, x, y, z + 0.4375f, x + 1f, y + 1f, z + 0.5625f,
                        u0, v0, u1, v1, tint, sky, light);
                break;
            }
            case CARPET: {
                box(out, x, y, z, x + 1, y + 0.0625f, z + 1, u0, v0, u1, v1, tint, sky, light);
                break;
            }
            default: {
                // Every remaining shape draws the boxes the geometry table measures, so a family
                // becomes visible as soon as its boxes exist instead of needing a case here.
                float[] boxes = new float[BlockGeometry.MAX_BOXES * 6];
                int count = BlockGeometry.boxes(block.shape, meta, boxes);
                for (int i = 0; i < count; i++) {
                    int o = i * 6;
                    box(out, x + boxes[o], y + boxes[o + 1], z + boxes[o + 2],
                            x + boxes[o + 3], y + boxes[o + 4], z + boxes[o + 5],
                            u0, v0, u1, v1, tint, sky, light);
                }
                break;
            }
        }
    }

    /**
     * Whether a bars cell connects to the neighbour at (lx, y, lz). Bars reach another bars block
     * or anything solid, as in the reference, and not across a chunk edge.
     */
    private static boolean barsConnects(Chunk chunk, int lx, int y, int lz) {
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15) return false;
        Block neighbour = Blocks.get(chunk.getBlockId(lx, y, lz));
        return neighbour.solid || neighbour.shape == BlockShape.BARS;
    }

    /** Emits all six faces of a box, used by the shaped blocks. */
    private static void box(Sink out, float x0, float y0, float z0, float x1, float y1, float z1,
                            float u0, float v0, float u1, float v1,
                            int tint, int sky, int light) {
        face(out, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0,
                u0, v0, u1, v1, tint, SHADE_TOP, sky, light);
        face(out, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1,
                u0, v0, u1, v1, tint, SHADE_BOTTOM, sky, light);
        face(out, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0,
                u0, v0, u1, v1, tint, SHADE_SIDE_Z, sky, light);
        face(out, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1,
                u0, v0, u1, v1, tint, SHADE_SIDE_Z, sky, light);
        face(out, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0,
                u0, v0, u1, v1, tint, SHADE_SIDE_X, sky, light);
        face(out, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1,
                u0, v0, u1, v1, tint, SHADE_SIDE_X, sky, light);
    }

    private static void emitCross(Sink out, Chunk self, Chunk north, Chunk south, Chunk west,                                  Chunk east, int lx, int y, int lz, int x, int z,
                                  float u0, float v0, float u1, float v1, int tint) {
        float inset = 0.15f;
        int sky = skyAt(self, north, south, west, east, lx, y, lz);
        int light = blockLightAt(self, north, south, west, east, lx, y, lz);
        face(out,
                x + inset, y, z + inset,
                x + inset, y + 1, z + inset,
                x + 1 - inset, y + 1, z + 1 - inset,
                x + 1 - inset, y, z + 1 - inset,
                u0, v0, u1, v1, tint, 1f, sky, light);
        face(out,
                x + 1 - inset, y, z + inset,
                x + 1 - inset, y + 1, z + inset,
                x + inset, y + 1, z + 1 - inset,
                x + inset, y, z + 1 - inset,
                u0, v0, u1, v1, tint, 1f, sky, light);
    }

    private static void face(Sink out,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1,
                             int tint, float shade, int skyLight, int blockLight) {
        float tr = ((tint >> 16) & 0xFF) / 255f * shade;
        float tg = ((tint >> 8) & 0xFF) / 255f * shade;
        float tb = (tint & 0xFF) / 255f * shade;
        float sky = skyLight / 15f;
        float block = blockLight / 15f;
        out.vertex(x0, y0, z0, u0, v0, sky, block, tr, tg, tb);
        out.vertex(x1, y1, z1, u0, v1, sky, block, tr, tg, tb);
        out.vertex(x2, y2, z2, u1, v1, sky, block, tr, tg, tb);
        out.vertex(x0, y0, z0, u0, v0, sky, block, tr, tg, tb);
        out.vertex(x2, y2, z2, u1, v1, sky, block, tr, tg, tb);
        out.vertex(x3, y3, z3, u1, v0, sky, block, tr, tg, tb);
    }
}
