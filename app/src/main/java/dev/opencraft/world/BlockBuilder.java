package dev.opencraft.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.opencraft.render.TextureStyle;

/**
 * Fluent builder behind the {@link Blocks} data table. Registration happens in
 * {@link #build()}, so declaration order in {@code Blocks} equals runtime id order.
 */
final class BlockBuilder {

    private final String key;
    private String name;
    private int color = 0xFFFFFF;
    private TextureStyle style = TextureStyle.SOLID;
    private float hardness = 1f;
    private float resistance = 1f;
    private int light = 0;
    private int states = 1;
    private boolean solid = true;
    private boolean opaque = true;
    private boolean cutout = false;
    private boolean liquid = false;
    private boolean plant = false;
    private boolean gravity = false;
    private boolean replaceable = false;
    private BlockShape shape = BlockShape.CUBE;
    private float collisionHeight = 1f;

    BlockBuilder(String key) {
        this.key = key;
        this.name = titleCase(key);
    }

    BlockBuilder name(String value) {
        name = value;
        return this;
    }

    BlockBuilder color(int value) {
        color = value;
        return this;
    }

    BlockBuilder style(TextureStyle value) {
        style = value;
        return this;
    }

    BlockBuilder hardness(float value) {
        hardness = value;
        return this;
    }

    BlockBuilder resistance(float value) {
        resistance = value;
        return this;
    }

    BlockBuilder light(int value) {
        light = value;
        return this;
    }

    BlockBuilder states(int value) {
        states = value;
        return this;
    }

    BlockBuilder solid(boolean value) {
        solid = value;
        return this;
    }

    BlockBuilder opaque(boolean value) {
        opaque = value;
        return this;
    }

    BlockBuilder cutout() {
        cutout = true;
        return this;
    }

    BlockBuilder liquid() {
        liquid = true;
        return this;
    }

    BlockBuilder plant() {
        plant = true;
        solid = false;
        opaque = false;
        cutout = true;
        replaceable = true;
        return this;
    }

    BlockBuilder gravity() {
        gravity = true;
        return this;
    }

    BlockBuilder replaceable() {
        replaceable = true;
        return this;
    }

    /** Sets the geometry family and the collision height that belongs to it. */
    BlockBuilder shape(BlockShape value) {
        shape = value;
        switch (value) {
            case SLAB:
                collisionHeight = 0.5f;
                break;
            case CARPET:
                collisionHeight = 0.0625f;
                break;
            case STAIRS:
            case FENCE:
            case WALL:
            case PANE:
            case CROSS:
            case CUBE:
            default:
                collisionHeight = 1f;
                break;
        }
        return this;
    }

    /** Overrides the collision height, for shapes that are thin but walkable. */
    BlockBuilder collisionHeight(float value) {
        collisionHeight = value;
        return this;
    }

    Block build() {
        Block block = new Block(Blocks.count(), key, name, hardness, resistance, light, solid, opaque,
                cutout, liquid, plant, gravity, replaceable, color, style, states, shape,
                collisionHeight);
        Blocks.register(block);
        return block;
    }

    private static String titleCase(String key) {
        StringBuilder sb = new StringBuilder(key.length());
        boolean upper = true;
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (c == '_') {
                sb.append(' ');
                upper = true;
            } else {
                sb.append(upper ? Character.toUpperCase(c) : c);
                upper = false;
            }
        }
        return sb.toString();
    }
}
