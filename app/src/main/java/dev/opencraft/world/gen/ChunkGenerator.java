package dev.opencraft.world.gen;

import dev.opencraft.world.Chunk;

/** The generation contract a dimension has to satisfy. */
public interface ChunkGenerator {

    /** Fills one chunk with terrain, features and structures. */
    void generate(Chunk chunk);

    /** The biome at a ground position. */
    Biome biomeAt(int x, int z);

    /** A safe standing height at this column, above liquids and inside the world. */
    int surfaceHeight(int x, int z);
}
