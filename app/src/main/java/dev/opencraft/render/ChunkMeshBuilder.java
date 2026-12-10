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

/**
 * Turns a chunk's block array into a triangle mesh.
 *
 * <p>Only exposed faces are emitted: a face is skipped when the neighbour occludes it, which is
 * what keeps a 16x384x16 column cheap enough to draw on a phone. Plants become cross models,
 * liquids emit their surface plus visible sides, everything else is a cube face.
 * Per-face light is a constant shading factor until the light engine arrives.</p>
 */
public final class ChunkMeshBuilder {

    private static final int FLOATS_PER_VERTEX = 6;
    private static final int STRIDE_BYTES = FLOATS_PER_VERTEX * 4;

    private static final float SHADE_TOP = 1.0f;
    private static final float SHADE_BOTTOM = 0.5f;
    private static final float SHADE_SIDE_Z = 0.82f;
    private static final float SHADE_SIDE_X = 0.68f;

    /** A finished, immutable mesh uploaded on demand from a direct float buffer. */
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
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount);
        }
    }

    /** Growable vertex sink. */
    private static final class Sink {
        private float[] data = new float[8192];
        private int size;

        void vertex(float x, float y, float z, float u, float v, float light) {
            if (size + FLOATS_PER_VERTEX > data.length) {
                data = Arrays.copyOf(data, data.length * 2);
            }
            data[size++] = x;
            data[size++] = y;
            data[size++] = z;
            data[size++] = u;
            data[size++] = v;
            data[size++] = light;
        }

        int vertexCount() {
            return size / FLOATS_PER_VERTEX;
        }

        FloatBuffer toBuffer() {
            ByteBuffer bytes = ByteBuffer.allocateDirect(size * 4).order(ByteOrder.nativeOrder());
            FloatBuffer floats = bytes.asFloatBuffer();
            floats.put(data, 0, size);
            floats.flip();
            return floats;
        }
    }

    private ChunkMeshBuilder() {
    }

    public static Mesh build(World world, Chunk chunk, TextureAtlas atlas) {
        Sink sink = new Sink();
        int baseX = chunk.x << 4;
        int baseZ = chunk.z << 4;

        for (int y = Chunk.MIN_Y; y < Chunk.MAX_Y; y++) {
            for (int lx = 0; lx < Chunk.SIZE; lx++) {
                for (int lz = 0; lz < Chunk.SIZE; lz++) {
                    int id = chunk.getBlockId(lx, y, lz);
                    if (id == 0) continue;
                    Block block = Blocks.get(id);
                    int worldX = baseX + lx;
                    int worldZ = baseZ + lz;
                    float u0 = atlas.u0(block);
                    float u1 = atlas.u1(block);
                    float v0 = atlas.v0(block);
                    float v1 = atlas.v1(block);

                    if (block.plant) {
                        emitCross(sink, worldX, y, worldZ, u0, v0, u1, v1);
                    } else if (block.liquid) {
                        emitLiquid(sink, world, block, worldX, y, worldZ, u0, v0, u1, v1);
                    } else if (block.solid) {
                        emitCube(sink, world, worldX, y, worldZ, u0, v0, u1, v1);
                    }
                }
            }
        }

        return new Mesh(sink.toBuffer(), sink.vertexCount());
    }

    private static void emitCube(Sink out, World world, int x, int y, int z,
                                 float u0, float v0, float u1, float v1) {
        float x0 = x;
        float x1 = x + 1f;
        float y0 = y;
        float y1 = y + 1f;
        float z0 = z;
        float z1 = z + 1f;

        if (!isOccluding(world, x, y + 1, z)) {
            quad(out, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, u0, v0, u1, v1, SHADE_TOP);
        }
        if (!isOccluding(world, x, y - 1, z)) {
            quad(out, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, u0, v0, u1, v1, SHADE_BOTTOM);
        }
        if (!isOccluding(world, x, y, z - 1)) {
            quad(out, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, u0, v0, u1, v1, SHADE_SIDE_Z);
        }
        if (!isOccluding(world, x, y, z + 1)) {
            quad(out, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, u0, v0, u1, v1, SHADE_SIDE_Z);
        }
        if (!isOccluding(world, x - 1, y, z)) {
            quad(out, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, u0, v0, u1, v1, SHADE_SIDE_X);
        }
        if (!isOccluding(world, x + 1, y, z)) {
            quad(out, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, u0, v0, u1, v1, SHADE_SIDE_X);
        }
    }

    private static void emitLiquid(Sink out, World world, Block block, int x, int y, int z,
                                   float u0, float v0, float u1, float v1) {
        boolean aboveLiquid = world.blockIdAt(x, y + 1, z) == block.id;
        float surface = aboveLiquid ? y + 1f : y + 0.88f;
        if (!aboveLiquid) {
            quad(out, x, surface, z + 1, x + 1, surface, z + 1, x + 1, surface, z, x, surface, z,
                    u0, v0, u1, v1, SHADE_TOP);
        }
        if (world.blockIdAt(x, y, z - 1) != block.id) {
            quad(out, x, y, z, x, surface, z, x + 1, surface, z, x + 1, y, z,
                    u0, v0, u1, v1, SHADE_SIDE_Z);
        }
        if (world.blockIdAt(x, y, z + 1) != block.id) {
            quad(out, x + 1, y, z + 1, x + 1, surface, z + 1, x, surface, z + 1, x, y, z + 1,
                    u0, v0, u1, v1, SHADE_SIDE_Z);
        }
        if (world.blockIdAt(x - 1, y, z) != block.id) {
            quad(out, x, y, z + 1, x, surface, z + 1, x, surface, z, x, y, z,
                    u0, v0, u1, v1, SHADE_SIDE_X);
        }
        if (world.blockIdAt(x + 1, y, z) != block.id) {
            quad(out, x + 1, y, z, x + 1, surface, z, x + 1, surface, z + 1, x + 1, y, z + 1,
                    u0, v0, u1, v1, SHADE_SIDE_X);
        }
    }

    private static void emitCross(Sink out, int x, int y, int z,
                                  float u0, float v0, float u1, float v1) {
        float light = 0.95f;
        float inset = 0.15f;
        quad(out,
                x + inset, y, z + inset,
                x + inset, y + 1, z + inset,
                x + 1 - inset, y + 1, z + 1 - inset,
                x + 1 - inset, y, z + 1 - inset,
                u0, v0, u1, v1, light);
        quad(out,
                x + 1 - inset, y, z + inset,
                x + 1 - inset, y + 1, z + inset,
                x + inset, y + 1, z + 1 - inset,
                x + inset, y, z + 1 - inset,
                u0, v0, u1, v1, light);
    }

    private static void quad(Sink out,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1, float light) {
        out.vertex(x0, y0, z0, u0, v0, light);
        out.vertex(x1, y1, z1, u0, v1, light);
        out.vertex(x2, y2, z2, u1, v1, light);
        out.vertex(x0, y0, z0, u0, v0, light);
        out.vertex(x2, y2, z2, u1, v1, light);
        out.vertex(x3, y3, z3, u1, v0, light);
    }

    private static boolean isOccluding(World world, int x, int y, int z) {
        return Blocks.get(world.blockIdAt(x, y, z)).opaque;
    }
}
