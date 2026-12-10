package dev.opencraft.render;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Arrays;

import dev.opencraft.world.Block;
import dev.opencraft.world.Blocks;
import dev.opencraft.world.Chunk;
import dev.opencraft.world.World;
import dev.opencraft.world.gen.Biome;

/**
 * Turns a chunk into two meshes: the opaque one and the transparent liquid one.
 *
 * <p>Performance rules that keep a phone smooth:</p>
 * <ul>
 *   <li>Only non-empty sections are visited.</li>
 *   <li>Neighbour lookups use the chunk's own array, and the four adjacent chunks for border
 *       cells, instead of a hash map lookup per face.</li>
 *   <li>Nothing here generates terrain: a missing neighbour simply does not occlude.</li>
 *   <li>Every vertex carries the biome tint for its column, so neighbouring biomes are visible
 *       without a second pass.</li>
 * </ul>
 */
public final class ChunkMeshBuilder {

    private static final int FLOATS_PER_VERTEX = 9; // position 3, uv 2, light 1, tint 3
    private static final int STRIDE_BYTES = FLOATS_PER_VERTEX * 4;

    private static final float SHADE_TOP = 1.0f;
    private static final float SHADE_BOTTOM = 0.5f;
    private static final float SHADE_SIDE_Z = 0.82f;
    private static final float SHADE_SIDE_X = 0.68f;

    private static final int WHITE = 0xFFFFFF;

    /** One uploaded mesh. */
    public static final class Mesh {
        private final FloatBuffer buffer;
        public final int vertexCount;

        Mesh(FloatBuffer buffer, int vertexCount) {
            this.buffer = buffer;
            this.vertexCount = vertexCount;
        }

        public boolean isEmpty() {
            return vertexCount == 0;
        }

        public void draw(ShaderProgram program) {
            if (vertexCount == 0) return;
            buffer.position(0);
            GLES20.glVertexAttribPointer(program.aPos, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer);
            buffer.position(3);
            GLES20.glVertexAttribPointer(program.aUv, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer);
            buffer.position(5);
            GLES20.glVertexAttribPointer(program.aLight, 1, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer);
            buffer.position(6);
            GLES20.glVertexAttribPointer(program.aTint, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount);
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
    }

    private static final class Sink {
        private float[] data = new float[16384];
        private int size;

        void vertex(float x, float y, float z, float u, float v, float light,
                    float tr, float tg, float tb) {
            if (size + FLOATS_PER_VERTEX > data.length) {
                data = Arrays.copyOf(data, data.length * 2);
            }
            data[size++] = x;
            data[size++] = y;
            data[size++] = z;
            data[size++] = u;
            data[size++] = v;
            data[size++] = light;
            data[size++] = tr;
            data[size++] = tg;
            data[size++] = tb;
        }

        int vertexCount() {
            return size / FLOATS_PER_VERTEX;
        }

        FloatBuffer toBuffer() {
            ByteBuffer bytes = ByteBuffer.allocateDirect(Math.max(1, size) * 4)
                    .order(ByteOrder.nativeOrder());
            FloatBuffer floats = bytes.asFloatBuffer();
            floats.put(data, 0, size);
            floats.flip();
            return floats;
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

        // Biome tint is sampled on a 4x4 grid per chunk and reused for the 4x4 cell it covers,
        // which is far cheaper than one biome evaluation per column and still shows the border
        // between neighbouring biomes.
        int[] grassTint = new int[16];
        int[] waterTint = new int[16];
        for (int gx = 0; gx < 4; gx++) {
            for (int gz = 0; gz < 4; gz++) {
                Biome biome = world.generator().biomeAt(baseX + gx * 4 + 2, baseZ + gz * 4 + 2);
                grassTint[gx * 4 + gz] = biome.foliageTint;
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
                        int tint = tintOf(block, grassTint[column], waterTint[column]);

                        if (block.plant) {
                            emitCross(opaque, worldX, y, baseZ + lz, u0, v0, u1, v1, tint);
                        } else if (block.liquid) {
                            emitLiquid(liquid, chunk, north, south, west, east, block,
                                    lx, y, lz, worldX, baseZ + lz, u0, v0, u1, v1, tint);
                        } else if (block.solid) {
                            emitCube(opaque, chunk, north, south, west, east,
                                    lx, y, lz, worldX, baseZ + lz, u0, v0, u1, v1, tint);
                        }
                    }
                }
            }
        }

        return new ChunkMeshes(new Mesh(opaque.toBuffer(), opaque.vertexCount()),
                new Mesh(liquid.toBuffer(), liquid.vertexCount()));
    }

    private static int tintOf(Block block, int grassTint, int waterTint) {
        if (block.style == TextureStyle.LEAVES || block.style == TextureStyle.PLANT
                || block.style == TextureStyle.FLOWER || block.style == TextureStyle.CROP
                || block == Blocks.GRASS_BLOCK) {
            return grassTint;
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

    private static boolean occludes(Chunk self, Chunk north, Chunk south, Chunk west, Chunk east,
                                    int lx, int y, int lz) {
        return Blocks.get(blockAt(self, north, south, west, east, lx, y, lz)).opaque;
    }

    private static void emitCube(Sink out, Chunk self, Chunk north, Chunk south, Chunk west,
                                 Chunk east, int lx, int y, int lz, int x, int z,
                                 float u0, float v0, float u1, float v1, int tint) {
        float x0 = x;
        float x1 = x + 1f;
        float y0 = y;
        float y1 = y + 1f;
        float z0 = z;
        float z1 = z + 1f;

        if (!occludes(self, north, south, west, east, lx, y + 1, lz)) {
            quad(out, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0,
                    u0, v0, u1, v1, SHADE_TOP, tint);
        }
        if (!occludes(self, north, south, west, east, lx, y - 1, lz)) {
            quad(out, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1,
                    u0, v0, u1, v1, SHADE_BOTTOM, tint);
        }
        if (!occludes(self, north, south, west, east, lx, y, lz - 1)) {
            quad(out, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0,
                    u0, v0, u1, v1, SHADE_SIDE_Z, tint);
        }
        if (!occludes(self, north, south, west, east, lx, y, lz + 1)) {
            quad(out, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1,
                    u0, v0, u1, v1, SHADE_SIDE_Z, tint);
        }
        if (!occludes(self, north, south, west, east, lx - 1, y, lz)) {
            quad(out, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0,
                    u0, v0, u1, v1, SHADE_SIDE_X, tint);
        }
        if (!occludes(self, north, south, west, east, lx + 1, y, lz)) {
            quad(out, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1,
                    u0, v0, u1, v1, SHADE_SIDE_X, tint);
        }
    }

    private static void emitLiquid(Sink out, Chunk self, Chunk north, Chunk south, Chunk west,
                                   Chunk east, Block block, int lx, int y, int lz, int x, int z,
                                   float u0, float v0, float u1, float v1, int tint) {
        boolean aboveLiquid = blockAt(self, north, south, west, east, lx, y + 1, lz) == block.id;
        float surface = aboveLiquid ? y + 1f : y + 0.88f;
        if (!aboveLiquid) {
            quad(out, x, surface, z + 1, x + 1, surface, z + 1, x + 1, surface, z, x, surface, z,
                    u0, v0, u1, v1, SHADE_TOP, tint);
        }
        if (blockAt(self, north, south, west, east, lx, y, lz - 1) != block.id) {
            quad(out, x, y, z, x, surface, z, x + 1, surface, z, x + 1, y, z,
                    u0, v0, u1, v1, SHADE_SIDE_Z, tint);
        }
        if (blockAt(self, north, south, west, east, lx, y, lz + 1) != block.id) {
            quad(out, x + 1, y, z + 1, x + 1, surface, z + 1, x, surface, z + 1, x, y, z + 1,
                    u0, v0, u1, v1, SHADE_SIDE_Z, tint);
        }
        if (blockAt(self, north, south, west, east, lx - 1, y, lz) != block.id) {
            quad(out, x, y, z + 1, x, surface, z + 1, x, surface, z, x, y, z,
                    u0, v0, u1, v1, SHADE_SIDE_X, tint);
        }
        if (blockAt(self, north, south, west, east, lx + 1, y, lz) != block.id) {
            quad(out, x + 1, y, z, x + 1, surface, z, x + 1, surface, z + 1, x + 1, y, z + 1,
                    u0, v0, u1, v1, SHADE_SIDE_X, tint);
        }
    }

    private static void emitCross(Sink out, int x, int y, int z,
                                  float u0, float v0, float u1, float v1, int tint) {
        float light = 0.95f;
        float inset = 0.15f;
        quad(out,
                x + inset, y, z + inset,
                x + inset, y + 1, z + inset,
                x + 1 - inset, y + 1, z + 1 - inset,
                x + 1 - inset, y, z + 1 - inset,
                u0, v0, u1, v1, light, tint);
        quad(out,
                x + 1 - inset, y, z + inset,
                x + 1 - inset, y + 1, z + inset,
                x + inset, y + 1, z + 1 - inset,
                x + inset, y, z + 1 - inset,
                u0, v0, u1, v1, light, tint);
    }

    private static void quad(Sink out,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1, float light, int tint) {
        float tr = ((tint >> 16) & 0xFF) / 255f;
        float tg = ((tint >> 8) & 0xFF) / 255f;
        float tb = (tint & 0xFF) / 255f;
        out.vertex(x0, y0, z0, u0, v0, light, tr, tg, tb);
        out.vertex(x1, y1, z1, u0, v1, light, tr, tg, tb);
        out.vertex(x2, y2, z2, u1, v1, light, tr, tg, tb);
        out.vertex(x0, y0, z0, u0, v0, light, tr, tg, tb);
        out.vertex(x2, y2, z2, u1, v1, light, tr, tg, tb);
        out.vertex(x3, y3, z3, u1, v0, light, tr, tg, tb);
    }
}
