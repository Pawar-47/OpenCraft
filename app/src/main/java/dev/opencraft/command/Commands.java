package dev.opencraft.command;

import dev.opencraft.entity.Player;
import dev.opencraft.item.ItemStack;
import dev.opencraft.item.Items;
import dev.opencraft.world.Block;
import dev.opencraft.world.Blocks;
import dev.opencraft.world.World;
import dev.opencraft.world.gen.Biome;

/**
 * The command dispatcher.
 *
 * <p>Commands operate on the live world and player, exactly as the reference version's do:
 * they move blocks, change the clock, hand out items, teleport and read world state. Each
 * command returns a feedback string, which the activity shows as a toast.</p>
 */
public final class Commands {

    private static final String[] NAMES = {
            "help", "seed", "stats", "selftest", "time", "weather", "gamerule", "tp", "setblock",
            "fill", "give", "clear", "gamemode", "fly", "biome", "locate", "difficulty", "kill",
            "view",
            "fog", "probe", "version"
    };

    private Commands() {
    }

    public static String run(String line, World world, Player player) {
        if (line == null) return "No command";
        String trimmed = line.trim();
        if (trimmed.startsWith("/")) trimmed = trimmed.substring(1);
        if (trimmed.isEmpty()) return "No command";

        String[] parts = trimmed.split("\\s+");
        String command = parts[0].toLowerCase();
        try {
            switch (command) {
                case "help":
                    return help();
                case "seed":
                    return "Seed: " + world.seed;
                case "stats":
                    return "blocks=" + Blocks.count()
                            + " items=" + Items.count()
                            + " biomes=" + dev.opencraft.world.gen.Biomes.count()
                            + " recipes=" + dev.opencraft.crafting.Recipes.all().size()
                            + " chunks=" + world.loadedChunks().size();
                case "selftest":
                    return selfTest(world);
                case "version":
                    return "OpenCraft phase 1, content parity work in progress";
                case "time":
                    return time(world, parts);
                case "weather":
                    return weather(world, parts);
                case "gamerule":
                    return gamerule(world, parts);
                case "tp":
                    return teleport(world, player, parts);
                case "setblock":
                    return setBlock(world, parts);
                case "fill":
                    return fill(world, parts);
                case "give":
                    return give(player, parts);
                case "clear":
                    player.inventory.clear();
                    return "Cleared the inventory";
                case "gamemode":
                    return gamemode(player, parts);
                case "fly":
                    player.toggleFlying();
                    return "Flying " + (player.flying ? "enabled" : "disabled");
                case "fog":
                    world.fog = !world.fog;
                    return "Fog " + (world.fog ? "enabled" : "disabled");
                case "view":
                    return view(world, parts);
                case "probe":
                    world.probe = !world.probe;
                    return "Probe cube " + (world.probe ? "shown" : "hidden");
                case "biome":
                    return biome(world, player);
                case "locate":
                    return locate(world, player, parts);
                case "difficulty":
                    return difficulty(world, parts);
                case "kill":
                    player.health = 0f;
                    return "Killed " + "player";
                default:
                    return "Unknown command: " + command + " (try /help)";
            }
        } catch (NumberFormatException e) {
            return "Invalid number in /" + command;
        } catch (ArrayIndexOutOfBoundsException e) {
            return "Missing argument for /" + command;
        }
    }

    public static String[] names() {
        return NAMES.clone();
    }

    private static String help() {
        StringBuilder sb = new StringBuilder("Commands: ");
        for (int i = 0; i < NAMES.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append('/').append(NAMES[i]);
        }
        return sb.toString();
    }

    /** The render distance: how far the renderer keeps chunks loaded, meshed and drawn. */
    private static String view(World world, String[] parts) {
        if (parts.length >= 2) {
            try {
                world.setViewChunks(Integer.parseInt(parts[1]));
            } catch (NumberFormatException problem) {
                return "Usage: /view <" + World.MIN_VIEW_CHUNKS + ".." + World.MAX_VIEW_CHUNKS + ">";
            }
        }
        return "Render distance: " + world.viewChunks + " chunks ("
                + (world.viewChunks * 16) + " blocks)";
    }

    private static String time(World world, String[] parts) {
        if (parts.length < 2) return "Time: " + world.gameTime % World.DAY_LENGTH;
        String action = parts[1].toLowerCase();
        if (action.equals("query")) {
            return "Time: " + (world.gameTime % World.DAY_LENGTH) + " (" + (world.isDay() ? "day" : "night") + ")";
        }
        if (parts.length < 3) return "Usage: /time set|add <value>";
        long value;
        switch (parts[2].toLowerCase()) {
            case "day": value = 1000; break;
            case "noon": value = 6000; break;
            case "night": value = 13000; break;
            case "midnight": value = 18000; break;
            case "sunrise": value = 23000; break;
            default: value = Long.parseLong(parts[2]);
        }
        if (action.equals("set")) {
            world.gameTime = (world.gameTime / World.DAY_LENGTH) * World.DAY_LENGTH + value;
            return "Set the time to " + value;
        }
        if (action.equals("add")) {
            world.gameTime += value;
            return "Added " + value + " to the time";
        }
        return "Usage: /time set|add|query";
    }

    private static String weather(World world, String[] parts) {
        if (parts.length < 2) return "Weather: " + (world.weather == 0 ? "clear" : world.weather == 1 ? "rain" : "thunder");
        switch (parts[1].toLowerCase()) {
            case "clear":
                world.weather = 0;
                world.weatherTicks = parts.length > 2 ? Integer.parseInt(parts[2]) : 6000;
                return "Weather set to clear";
            case "rain":
                world.weather = 1;
                world.weatherTicks = parts.length > 2 ? Integer.parseInt(parts[2]) : 6000;
                return "Weather set to rain";
            case "thunder":
                world.weather = 2;
                world.weatherTicks = parts.length > 2 ? Integer.parseInt(parts[2]) : 6000;
                return "Weather set to thunder";
            default:
                return "Usage: /weather clear|rain|thunder [ticks]";
        }
    }

    private static String gamerule(World world, String[] parts) {
        if (parts.length < 2) {
            StringBuilder sb = new StringBuilder();
            for (java.util.Map.Entry<String, String> entry : world.gamerules.entrySet()) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(entry.getKey()).append('=').append(entry.getValue());
            }
            return sb.toString();
        }
        String name = parts[1];
        if (parts.length < 3) {
            String value = world.gamerule(name);
            return value == null ? "Unknown game rule: " + name : name + " = " + value;
        }
        if (!world.setGamerule(name, parts[2])) return "Unknown game rule: " + name;
        return "Set " + name + " to " + parts[2];
    }

    private static String teleport(World world, Player player, String[] parts) {
        if (parts.length == 3) {
            player.x = relative(parts[1], player.x);
            player.z = relative(parts[2], player.z);
            player.moveToSurface(world);
            return "Teleported to " + Math.round(player.x) + ", " + Math.round(player.y) + ", " + Math.round(player.z);
        }
        if (parts.length < 4) return "Usage: /tp <x> <y> <z>";
        player.x = relative(parts[1], player.x);
        player.y = relative(parts[2], player.y);
        player.z = relative(parts[3], player.z);
        player.vy = 0;
        return "Teleported to " + Math.round(player.x) + ", " + Math.round(player.y) + ", " + Math.round(player.z);
    }

    private static double relative(String token, double current) {
        if (token.startsWith("~")) {
            if (token.length() == 1) return current;
            return current + Double.parseDouble(token.substring(1));
        }
        return Double.parseDouble(token);
    }

    private static String setBlock(World world, String[] parts) {
        if (parts.length < 5) return "Usage: /setblock <x> <y> <z> <block>";
        int x = (int) Double.parseDouble(parts[1]);
        int y = (int) Double.parseDouble(parts[2]);
        int z = (int) Double.parseDouble(parts[3]);
        Block block = Blocks.byKey(parts[4]);
        if (block == Blocks.AIR && !parts[4].equals("air")) return "Unknown block: " + parts[4];
        world.setBlockId(x, y, z, block.id);
        return "Set " + x + " " + y + " " + z + " to " + block.key;
    }

    private static String fill(World world, String[] parts) {
        if (parts.length < 8) return "Usage: /fill <x1> <y1> <z1> <x2> <y2> <z2> <block>";
        int x1 = (int) Double.parseDouble(parts[1]);
        int y1 = (int) Double.parseDouble(parts[2]);
        int z1 = (int) Double.parseDouble(parts[3]);
        int x2 = (int) Double.parseDouble(parts[4]);
        int y2 = (int) Double.parseDouble(parts[5]);
        int z2 = (int) Double.parseDouble(parts[6]);
        Block block = Blocks.byKey(parts[7]);
        if (block == Blocks.AIR && !parts[7].equals("air")) return "Unknown block: " + parts[7];

        int minX = Math.min(x1, x2);
        int minY = Math.min(y1, y2);
        int minZ = Math.min(z1, z2);
        int maxX = Math.max(x1, x2);
        int maxY = Math.max(y1, y2);
        int maxZ = Math.max(z1, z2);
        long volume = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        if (volume > 32768L) return "Too many blocks: " + volume + " (limit 32768)";

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    world.setBlockId(x, y, z, block.id);
                }
            }
        }
        return "Filled " + volume + " blocks with " + block.key;
    }

    private static String give(Player player, String[] parts) {
        if (parts.length < 2) return "Usage: /give <item> [count]";
        Items.Item item = Items.byKey(parts[1]);
        if (item == null) return "Unknown item: " + parts[1];
        int count = parts.length > 2 ? Integer.parseInt(parts[2]) : 1;
        if (count <= 0) return "Count must be positive";
        ItemStack stack = new ItemStack(item.id, Math.min(count, item.maxStack));
        boolean added = player.inventory.add(stack);
        return added ? "Gave " + count + "x " + item.name : "Inventory full";
    }

    private static String gamemode(Player player, String[] parts) {
        if (parts.length < 2) return "Usage: /gamemode creative|survival|spectator";
        switch (parts[1].toLowerCase()) {
            case "creative":
            case "1":
                player.flying = true;
                return "Game mode set to creative flight";
            case "survival":
            case "0":
                player.flying = false;
                return "Game mode set to survival";
            case "spectator":
            case "3":
                player.flying = true;
                return "Game mode set to spectator flight";
            default:
                return "Unknown game mode: " + parts[1];
        }
    }

    private static String biome(World world, Player player) {
        int x = (int) Math.floor(player.x);
        int z = (int) Math.floor(player.z);
        Biome biome = world.generator().biomeAt(x, z);
        return "Biome: " + biome.name + " (" + biome.key + ")"
                + " temperature=" + round(biome.temperature) + " downfall=" + round(biome.downfall);
    }

    private static String locate(World world, Player player, String[] parts) {
        if (parts.length < 3 || !parts[1].equalsIgnoreCase("biome")) {
            return "Usage: /locate biome <biome_id>";
        }
        String target = parts[2];
        int startX = (int) Math.floor(player.x) >> 4;
        int startZ = (int) Math.floor(player.z) >> 4;
        for (int radius = 1; radius <= 48; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    Biome biome = world.generator().biomeAt((startX + dx) << 4, (startZ + dz) << 4);
                    if (biome.key.equals(target)) {
                        return "Found " + biome.key + " at chunk " + (startX + dx) + ", " + (startZ + dz);
                    }
                }
            }
        }
        return "No " + target + " biome within 48 chunks";
    }

    private static String difficulty(World world, String[] parts) {
        if (parts.length < 2) return "difficulty = " + world.gamerules.get("difficulty");
        String value = parts[1].toLowerCase();
        if (!value.equals("peaceful") && !value.equals("easy") && !value.equals("normal") && !value.equals("hard")) {
            return "Usage: /difficulty peaceful|easy|normal|hard";
        }
        world.gamerules.put("difficulty", value);
        return "difficulty = " + value;
    }

    private static double round(float value) {
        return Math.round(value * 100.0) / 100.0;
    }

    /**
     * Runs the checks that can be performed in a live process: registry invariants, an empty
     * crafting grid that must not craft anything, and terrain determinism (the same seed and
     * chunk position produced by two fresh generators must give identical blocks).
     */
    private static String selfTest(World world) {
        StringBuilder report = new StringBuilder("selftest:");
        int failures = 0;

        try {
            Blocks.audit();
            report.append(" blocks=ok");
        } catch (RuntimeException e) {
            failures++;
            report.append(" blocks=FAIL(").append(e.getMessage()).append(')');
        }

        int items = Items.count();
        int biomes = dev.opencraft.world.gen.Biomes.count();
        int recipes = dev.opencraft.crafting.Recipes.all().size();
        report.append(" items=").append(items);
        report.append(" biomes=").append(biomes);
        report.append(" recipes=").append(recipes);
        if (items == 0 || biomes == 0 || recipes == 0) failures++;

        if (dev.opencraft.crafting.Recipes.craft(new ItemStack[9]) != null) {
            failures++;
            report.append(" empty-grid=FAIL");
        } else {
            report.append(" empty-grid=ok");
        }

        dev.opencraft.world.gen.TerrainGenerator first = new dev.opencraft.world.gen.TerrainGenerator(world.seed);
        dev.opencraft.world.Chunk a = new dev.opencraft.world.Chunk(5, -3);
        first.generate(a);
        dev.opencraft.world.gen.TerrainGenerator second = new dev.opencraft.world.gen.TerrainGenerator(world.seed);
        dev.opencraft.world.Chunk b = new dev.opencraft.world.Chunk(5, -3);
        second.generate(b);

        boolean identical = true;
        for (int y = dev.opencraft.world.Chunk.MIN_Y; y < dev.opencraft.world.Chunk.MAX_Y && identical; y++) {
            for (int lx = 0; lx < dev.opencraft.world.Chunk.SIZE && identical; lx++) {
                for (int lz = 0; lz < dev.opencraft.world.Chunk.SIZE; lz++) {
                    if (a.getBlockId(lx, y, lz) != b.getBlockId(lx, y, lz)) {
                        identical = false;
                        break;
                    }
                }
            }
        }
        if (identical) {
            report.append(" determinism=ok");
        } else {
            failures++;
            report.append(" determinism=FAIL");
        }

        report.append(" failures=").append(failures);
        return report.toString();
    }
}
