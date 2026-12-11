package dev.opencraft.render;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Arrays;

import dev.opencraft.entity.ItemEntity;
import dev.opencraft.entity.Mob;
import dev.opencraft.item.Items;
import dev.opencraft.world.Blocks;
import dev.opencraft.world.World;
/**
 * Draws mobs as two tinted boxes (body and head) with the atlas' neutral entity tile.
 *
 * <p>The reference models mobs as textured part hierarchies. Boxes are a first step, not a
 * substitute: the inventory marks mob models as `PARTIAL` until part models and animations
 * exist. Geometry is rebuilt per frame, which is cheap for the mob cap of 48.</p>
 */
public final class EntityRenderer {

    private static final int FLOATS_PER_VERTEX = 10; // position 3, uv 2, sky 1, block 1, tint 3
    private static final int STRIDE_BYTES = FLOATS_PER_VERTEX * 4;

    private float[] data = new float[65536];
    private int size;
    private FloatBuffer buffer;

    public void onSurfaceCreated() {
        buffer = ByteBuffer.allocateDirect(data.length * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
    }

    public void draw(World world, ShaderProgram program, TextureAtlas atlas) {
        size = 0;
        int tile = atlas.entityTile();
        float u0 = atlas.u0(tile);
        float u1 = atlas.u1(tile);
        float v0 = atlas.v0(tile);
        float v1 = atlas.v1(tile);

        for (Mob mob : world.mobs.mobs()) {
            double halfWidth = mob.type.width / 2.0;
            double height = mob.type.height;
            int sky = world.skyLightAt((int) Math.floor(mob.x),
                    (int) Math.floor(mob.y + 0.1), (int) Math.floor(mob.z));
            int block = world.blockLightAt((int) Math.floor(mob.x),
                    (int) Math.floor(mob.y + 0.1), (int) Math.floor(mob.z));

            if (mob.type.aquatic) {
                aquatic(mob, u0, v0, u1, v1, sky, block);
                continue;
            }

            double bodyTop = mob.y + height * 0.62;
            box(mob.x - halfWidth, mob.y, mob.z - halfWidth,
                    mob.x + halfWidth, bodyTop, mob.z + halfWidth,
                    u0, v0, u1, v1, sky, block, mob.type.bodyColor);

            double headHalf = halfWidth * 0.7;
            double headTop = Math.min(mob.y + height, bodyTop + height * 0.38);
            box(mob.x - headHalf, bodyTop, mob.z - headHalf,
                    mob.x + headHalf, headTop, mob.z + headHalf,
                    u0, v0, u1, v1, sky, block, mob.type.headColor);
        }

        for (ItemEntity item : world.mobs.items()) {
            int color = 0xE8E8E8;
            Items.Item prototype = item.stack.item();
            if (prototype != null && prototype.blockId != 0) {
                color = Blocks.get(prototype.blockId).color;
            }
            int sky = world.skyLightAt((int) Math.floor(item.x),
                    (int) Math.floor(item.y + 0.1), (int) Math.floor(item.z));
            int block = world.blockLightAt((int) Math.floor(item.x),
                    (int) Math.floor(item.y + 0.1), (int) Math.floor(item.z));
            double bob = Math.sin((item.age + item.x * 3.0 + item.z * 5.0) * 0.15) * 0.06;
            box(item.x - 0.14, item.y + 0.02 + bob, item.z - 0.14,
                    item.x + 0.14, item.y + 0.28 + bob, item.z + 0.14,
                    u0, v0, u1, v1, sky, block, color);
        }

        if (size == 0) return;
        flush(program);
    }

    /**
     * A single magenta cube at a world position, used as a probe: if it cannot be seen, the
     * world program, the atlas or the camera matrix is at fault; if it can, the missing thing
     * is the chunk geometry.
     */
    public void drawProbe(ShaderProgram program, TextureAtlas atlas, double x, double y, double z) {
        size = 0;
        int tile = atlas.tileOf(Blocks.get(Blocks.STONE.id));
        box(x - 0.5, y, z - 0.5, x + 0.5, y + 1.0, z + 0.5,
                atlas.u0(tile), atlas.v0(tile), atlas.u1(tile), atlas.v1(tile),
                15, 0, 0xFF20FF);
        if (size == 0) return;
        flush(program);
    }

    private void flush(ShaderProgram program) {
        if (buffer == null || buffer.capacity() < data.length) {
            buffer = ByteBuffer.allocateDirect(data.length * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
        }
        buffer.clear();
        buffer.put(data, 0, size);
        buffer.flip();

        buffer.position(0);
        GLES20.glVertexAttribPointer(program.aPos, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer);
        buffer.position(3);
        GLES20.glVertexAttribPointer(program.aUv, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer);
        buffer.position(5);
        GLES20.glVertexAttribPointer(program.aSky, 1, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer);
        buffer.position(6);
        GLES20.glVertexAttribPointer(program.aBlock, 1, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer);
        buffer.position(7);
        GLES20.glVertexAttribPointer(program.aTint, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer);

        GLES20.glEnableVertexAttribArray(program.aPos);
        GLES20.glEnableVertexAttribArray(program.aUv);
        GLES20.glEnableVertexAttribArray(program.aSky);
        GLES20.glEnableVertexAttribArray(program.aBlock);
        GLES20.glEnableVertexAttribArray(program.aTint);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, size / FLOATS_PER_VERTEX);
        GLES20.glDisableVertexAttribArray(program.aPos);
        GLES20.glDisableVertexAttribArray(program.aUv);
        GLES20.glDisableVertexAttribArray(program.aSky);
        GLES20.glDisableVertexAttribArray(program.aBlock);
        GLES20.glDisableVertexAttribArray(program.aTint);
    }

    /**
     * Water life: a fish, squid or dolphin built from a body oriented along its facing, a tail and
     * fins. A single tinted box was what made every mob read as a geometric box.
     */
    private void aquatic(Mob mob, float u0, float v0, float u1, float v1, int sky, int block) {
        double height = Math.max(0.3, mob.type.height);
        double forwardX = -Math.sin(Math.toRadians(mob.yaw));
        double forwardZ = -Math.cos(Math.toRadians(mob.yaw));
        int body = mob.type.bodyColor;
        int fin = 0xC8C8C8;

        if (mob.type.key.equals("squid")) {
            double centreY = mob.y + height * 0.55;
            oriented(mob.x, centreY, mob.z, forwardX, forwardZ,
                    height * 0.26, height * 0.22, height * 0.34, u0, v0, u1, v1, sky, block, body);
            for (int i = -1; i <= 1; i += 2) {
                double sideX = -forwardZ * i;
                double sideZ = forwardX * i;
                for (int j = 0; j < 4; j++) {
                    double offset = (j - 1.5) * height * 0.12;
                    oriented(mob.x + forwardX * offset + sideX * height * 0.12,
                            mob.y + height * 0.16,
                            mob.z + forwardZ * offset + sideZ * height * 0.12,
                            forwardX, forwardZ, height * 0.05, height * 0.04, height * 0.18,
                            u0, v0, u1, v1, sky, block, body);
                }
            }
            return;
        }

        double halfLength = height * 0.85;
        double cy = mob.y + height * 0.38;
        double halfHeight = height * 0.26;
        oriented(mob.x, cy, mob.z, forwardX, forwardZ,
                halfLength, height * 0.22, halfHeight, u0, v0, u1, v1, sky, block, body);

        // Tail fin behind the body, flat and taller than the body so it reads as a fin.
        oriented(mob.x - forwardX * (halfLength + height * 0.16), cy,
                mob.z - forwardZ * (halfLength + height * 0.16), forwardX, forwardZ,
                height * 0.14, height * 0.04, height * 0.34, u0, v0, u1, v1, sky, block, fin);
        // Dorsal fin along the top.
        oriented(mob.x, cy + halfHeight + height * 0.08, mob.z, forwardX, forwardZ,
                halfLength * 0.5, height * 0.035, height * 0.14, u0, v0, u1, v1, sky, block, fin);
        // Pectoral fins on both sides.
        double sideX = -forwardZ;
        double sideZ = forwardX;
        for (int i = -1; i <= 1; i += 2) {
            oriented(mob.x + sideX * height * 0.22 * i + forwardX * height * 0.15,
                    cy - height * 0.12,
                    mob.z + sideZ * height * 0.22 * i + forwardZ * height * 0.15,
                    forwardX, forwardZ, height * 0.22, height * 0.03, height * 0.18,
                    u0, v0, u1, v1, sky, block, fin);
        }

        if (mob.type.key.equals("dolphin")) {
            // A snout in front of the body.
            oriented(mob.x + forwardX * (halfLength + height * 0.10), cy,
                    mob.z + forwardZ * (halfLength + height * 0.10), forwardX, forwardZ,
                    height * 0.18, height * 0.10, height * 0.10, u0, v0, u1, v1, sky, block, fin);
        }
    }

    /** A box whose length lies along the facing and whose width lies across it. */
    private void oriented(double cx, double cy, double cz, double dirX, double dirZ,
                           double halfLength, double halfWidth, double halfHeight,
                           float u0, float v0, float u1, float v1,
                           int skyLight, int blockLight, int color) {
        double sideX = -dirZ;
        double sideZ = dirX;
        double lx = dirX * halfLength;
        double lz = dirZ * halfLength;
        double sx = sideX * halfWidth;
        double sz = sideZ * halfWidth;
        double y0 = cy - halfHeight;
        double y1 = cy + halfHeight;
        double ax = cx - lx - sx;
        double az = cz - lz - sz;
        double bx = cx + lx - sx;
        double bz = cz + lz - sz;
        double dx = cx + lx + sx;
        double dz = cz + lz + sz;
        double ex = cx - lx + sx;
        double ez = cz - lz + sz;
        face(ax, y1, az, bx, y1, bz, dx, y1, dz, ex, y1, ez, u0, v0, u1, v1, skyLight, blockLight, color);
        face(ax, y0, az, ex, y0, ez, dx, y0, dz, bx, y0, bz, u0, v0, u1, v1, skyLight, blockLight, color);
        face(ax, y0, az, bx, y0, bz, bx, y1, bz, ax, y1, az, u0, v0, u1, v1, skyLight, blockLight, color);
        face(bx, y0, bz, dx, y0, dz, dx, y1, dz, bx, y1, bz, u0, v0, u1, v1, skyLight, blockLight, color);
        face(dx, y0, dz, ex, y0, ez, ex, y1, ez, dx, y1, dz, u0, v0, u1, v1, skyLight, blockLight, color);
        face(ex, y0, ez, ax, y0, az, ax, y1, az, ex, y1, ez, u0, v0, u1, v1, skyLight, blockLight, color);
    }

    private void box(double x0, double y0, double z0, double x1, double y1, double z1,
                     float u0, float v0, float u1, float v1, int skyLight, int blockLight,
                     int color) {
        face(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, u0, v0, u1, v1, skyLight, blockLight, color);
        face(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, u0, v0, u1, v1, skyLight, blockLight, color);
        face(x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, u0, v0, u1, v1, skyLight, blockLight, color);
        face(x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, u0, v0, u1, v1, skyLight, blockLight, color);
        face(x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, u0, v0, u1, v1, skyLight, blockLight, color);
        face(x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, u0, v0, u1, v1, skyLight, blockLight, color);
    }

    private void face(double x0, double y0, double z0, double x1, double y1, double z1,
                      double x2, double y2, double z2, double x3, double y3, double z3,
                      float u0, float v0, float u1, float v1,
                      int skyLight, int blockLight, int color) {
        float tr = ((color >> 16) & 0xFF) / 255f;
        float tg = ((color >> 8) & 0xFF) / 255f;
        float tb = (color & 0xFF) / 255f;
        float sky = skyLight / 15f;
        float block = blockLight / 15f;
        vertex(x0, y0, z0, u0, v0, sky, block, tr, tg, tb);
        vertex(x1, y1, z1, u0, v1, sky, block, tr, tg, tb);
        vertex(x2, y2, z2, u1, v1, sky, block, tr, tg, tb);
        vertex(x0, y0, z0, u0, v0, sky, block, tr, tg, tb);
        vertex(x2, y2, z2, u1, v1, sky, block, tr, tg, tb);
        vertex(x3, y3, z3, u1, v0, sky, block, tr, tg, tb);
    }

    private void vertex(double x, double y, double z, float u, float v,
                        float sky, float block, float tr, float tg, float tb) {
        if (size + FLOATS_PER_VERTEX > data.length) {
            data = Arrays.copyOf(data, data.length * 2);
        }
        data[size++] = (float) x;
        data[size++] = (float) y;
        data[size++] = (float) z;
        data[size++] = u;
        data[size++] = v;
        data[size++] = sky;
        data[size++] = block;
        data[size++] = tr;
        data[size++] = tg;
        data[size++] = tb;
    }
}
