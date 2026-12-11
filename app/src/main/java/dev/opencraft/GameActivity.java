package dev.opencraft;

import android.app.Activity;
import android.app.AlertDialog;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.graphics.drawable.GradientDrawable;
import android.widget.Toast;

import java.io.File;

import dev.opencraft.command.Commands;
import dev.opencraft.crafting.CraftingScreen;
import dev.opencraft.crafting.Recipes;
import dev.opencraft.entity.Mob;
import dev.opencraft.entity.Player;
import dev.opencraft.item.ItemStack;
import dev.opencraft.item.Items;
import dev.opencraft.render.HudRenderer;
import dev.opencraft.render.WorldRenderer;
import dev.opencraft.render.TextureStyle;
import dev.opencraft.save.LevelStorage;
import dev.opencraft.world.Block;
import dev.opencraft.world.BlockShape;
import dev.opencraft.world.Blocks;
import dev.opencraft.world.NetherPortal;
import dev.opencraft.world.World;
import dev.opencraft.world.gen.TerrainGenerator;

/**
 * The game activity: owns the world, the player, persistence and the touch controls.
 *
 * <p>Controls are the Android translation of the desktop input set: the left third of the
 * screen is a movement stick, the right side looks around, a tap breaks a block, a hold or a
 * second finger places one, and dedicated buttons hold jump, sneak and flight.</p>
 */
public final class GameActivity extends Activity {

    private static final int FLAG_JUMP = 0;
    private static final int FLAG_SNEAK = 1;

    private GLSurfaceView surface;
    private World world;
    private World overworld;
    private World nether;
    private Player player;
    private WorldRenderer renderer;
    private LevelStorage storage;
    private Button slotLabel;
    private boolean renderProblemShown;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Diagnostics.install(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        reportPreviousRun();
        try {
            Blocks.audit();
        } catch (RuntimeException problem) {
            // A data mistake must not make the game unlaunchable: report it and continue.
            Diagnostics.record("block table", problem);
            toast("Block table problem: " + problem.getMessage());
        }
        try {
            if (Recipes.all().isEmpty()) {
                throw new IllegalStateException("recipe registry is empty");
            }
        } catch (RuntimeException problem) {
            Diagnostics.record("recipe table", problem);
            toast("Recipe table problem: " + problem.getMessage());
        }
        storage = new LevelStorage(new File(getFilesDir(), "world"));
        world = new World(0L);
        // Chunks are read back from disk on demand once the world starts evicting them, so the
        // store has to be in place before the level is loaded.
        world.setChunkSource(storage);

        Player loaded = storage.load(world);
        if (loaded != null) {
            player = loaded;
            // Put the player on top of the highest solid block in the column. A stale or
            // half-written save can otherwise leave the camera inside terrain, where every
            // surrounding face is culled and the screen looks like a grey wall.
            player.moveToSurface(world);
            player.setSpawn(player.x, player.y, player.z);
        } else {
            world.seed = System.nanoTime();
            world.reseed(world.seed);
            world.gameTime = 1000L;
            player = spawn(world);
            giveStartKit(player);
        }

        renderer = new WorldRenderer(world, player);
        overworld = world;
        nether = new World(World.Dimension.NETHER, world.seed);
        surface = new GLSurfaceView(this);
        surface.setEGLContextClientVersion(2);
        surface.setRenderer(renderer);
        surface.setOnTouchListener(new TouchControls());

        setContentView(buildLayout());
        updateSlotLabel();
        toast("Drag left to move, drag right to look, tap to break, hold or second finger to place");
        new android.os.Handler(getMainLooper()).postDelayed(() -> {
            String problem = WorldRenderer.startupError;
            if (problem != null) {
                toast("Renderer problem: " + problem);
                Diagnostics.note("renderer startup", problem);
            }
        }, 2000);

        // Death, respawn and a stopped render loop are checked on the UI thread, so the player
        // can be told instead of the app vanishing.
        final android.os.Handler ticker = new android.os.Handler(getMainLooper());
        ticker.postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    if (player.portalTicks >= 40) {
                        travel();
                    }
                    if (player.health <= 0f) {
                        player.respawn(world);
                        updateSlotLabel();
                        toast("You died");
                    }
                    String problem = WorldRenderer.renderError;
                    if (problem != null && !renderProblemShown) {
                        renderProblemShown = true;
                        if (surface != null) surface.onPause();
                        showReport("Render loop stopped (" + buildName() + ")", problem);
                    }
                } catch (RuntimeException ignored) {
                    // A dead player must never take the app down with them.
                }
                ticker.postDelayed(this, 500);
            }
        }, 500);
    }

    // ------------------------------------------------------------------ layout

    private FrameLayout buildLayout() {
        FrameLayout root = new FrameLayout(this);
        root.addView(surface, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // The right hand controls: a round jump button in the corner, sneak beside it, flight and
        // the inventory above, and the command prompt at the top, as the reference lays them out.
        FrameLayout rightCluster = new FrameLayout(this);
        addControl(rightCluster, holdButton("JUMP", FLAG_JUMP), 76,
                Gravity.BOTTOM | Gravity.END, 24, 24);
        addControl(rightCluster, holdButton("SNEAK", FLAG_SNEAK), 60,
                Gravity.BOTTOM | Gravity.END, 108, 24);
        addControl(rightCluster, tapButton("FLY", view -> {
            player.toggleFlying();
            toast("Flight " + (player.flying ? "on" : "off"));
        }), 56, Gravity.BOTTOM | Gravity.END, 26, 110);
        addControl(rightCluster, tapButton("CRAFT", view -> {
            // The button is the reference's inventory key: it opens the inventory screen, and
            // closes whatever container screen is open.
            if (world.crafting.open) {
                world.crafting.close(player.inventory);
            } else {
                world.crafting.open(false);
            }
            updateSlotLabel();
        }), 56, Gravity.BOTTOM | Gravity.END, 94, 96);
        addControl(rightCluster, tapButton("CMD", view -> showCommandPrompt()), 44,
                Gravity.TOP | Gravity.END, 20, 20);
        root.addView(rightCluster, matchParent());

        // The left hand controls: the slot buttons above the movement stick the HUD draws.
        FrameLayout leftCluster = new FrameLayout(this);
        addControl(leftCluster, tapButton("<", view -> {
            player.inventory.scroll(-1);
            updateSlotLabel();
        }), 44, Gravity.BOTTOM | Gravity.START, 24, 24);
        slotLabel = tapButton("1", view -> {
            player.inventory.selectSlot((player.inventory.selected + 1) % 9);
            updateSlotLabel();
        });
        addControl(leftCluster, slotLabel, 56, Gravity.BOTTOM | Gravity.START, 76, 70);
        addControl(leftCluster, tapButton(">", view -> {
            player.inventory.scroll(1);
            updateSlotLabel();
        }), 44, Gravity.BOTTOM | Gravity.START, 140, 24);
        root.addView(leftCluster, matchParent());

        return root;
    }

    /** Places a control button at a size and an anchored margin inside its cluster. */
    private void addControl(FrameLayout parent, View view, int sizeDp, int gravity,
                            int horizontalMargin, int verticalMargin) {
        int size = dp(sizeDp);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(size, size);
        params.gravity = gravity;
        int h = dp(horizontalMargin);
        int v = dp(verticalMargin);
        params.setMargins((gravity & Gravity.START) != 0 ? h : 0,
                (gravity & Gravity.TOP) != 0 ? v : 0,
                (gravity & Gravity.END) != 0 ? h : 0,
                (gravity & Gravity.BOTTOM) != 0 ? v : 0);
        parent.addView(view, params);
    }

    private FrameLayout.LayoutParams matchParent() {
        return new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    /** A round translucent control button, as the reference's touch interface draws them. */
    private Button controlButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(12f);
        button.setAllCaps(false);
        button.setTextColor(0xF2FFFFFF);
        button.setMinWidth(0);
        button.setMinHeight(0);
        button.setMinimumWidth(0);
        button.setMinimumHeight(0);
        button.setPadding(0, 0, 0, 0);
        button.setStateListAnimator(null);
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(0x5910181C);
        shape.setStroke(dp(2), 0x8CFFFFFF);
        button.setBackground(shape);
        return button;
    }

    private Button tapButton(String label, View.OnClickListener listener) {
        Button button = controlButton(label);
        button.setOnClickListener(listener);
        return button;
    }

    private Button holdButton(String label, int flag) {
        Button button = controlButton(label);
        button.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    setFlag(flag, true);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    setFlag(flag, false);
                    return true;
                default:
                    return false;
            }
        });
        return button;
    }

    private void setFlag(int flag, boolean value) {
        if (flag == FLAG_JUMP) player.inputJump = value;
        else if (flag == FLAG_SNEAK) player.inputSneak = value;
    }

    private void updateSlotLabel() {
        ItemStack stack = player.inventory.selectedStack();
        String name = stack == null ? "empty" : stack.name();
        slotLabel.setText((player.inventory.selected + 1) + ": " + name);
    }

    // ------------------------------------------------------------------ touch

    private final class TouchControls implements View.OnTouchListener {

        private int movePointer = -1;
        private int lookPointer = -1;
        private float moveOriginX;
        private float moveOriginY;
        private float lookLastX;
        private float lookLastY;
        private long lookDownTime;
        private long craftDownTime;
        private boolean lookMoved;

        @Override
        public boolean onTouch(View view, MotionEvent event) {
            if (world.crafting.open) {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    craftDownTime = System.currentTimeMillis();
                } else if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                    // A tap is the reference's left click; holding it is its shift click.
                    boolean shift = System.currentTimeMillis() - craftDownTime > 500L;
                    handleCraftTap(event.getX(), event.getY(), view, shift);
                }
                return true;
            }
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    float x = event.getX();
                    float y = event.getY();
                    if (x < view.getWidth() * 0.4f) {
                        movePointer = event.getPointerId(0);
                        moveOriginX = x;
                        moveOriginY = y;
                        // The stick is drawn where the finger goes down, as the reference does.
                        HudRenderer.stickActive = true;
                        HudRenderer.stickX = (x / view.getWidth()) * 2f - 1f;
                        HudRenderer.stickY = 1f - (y / view.getHeight()) * 2f;
                        HudRenderer.knobX = HudRenderer.stickX;
                        HudRenderer.knobY = HudRenderer.stickY;
                    } else {
                        lookPointer = event.getPointerId(0);
                        lookLastX = x;
                        lookLastY = y;
                        lookDownTime = System.currentTimeMillis();
                        lookMoved = false;
                    }
                    return true;
                }
                case MotionEvent.ACTION_POINTER_DOWN:
                    placeBlock();
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float scale = Math.max(120f, view.getWidth() * 0.1f);
                    for (int i = 0; i < event.getPointerCount(); i++) {
                        int id = event.getPointerId(i);
                        if (id == movePointer) {
                            float dx = (event.getX(i) - moveOriginX) / scale;
                            float dy = (event.getY(i) - moveOriginY) / scale;
                            player.inputStrafe = clampAxis(dx);
                            player.inputForward = clampAxis(-dy);
                            player.inputSprint = Math.abs(dx) + Math.abs(dy) > 0.98f;
                            // The stick knob follows the finger, clamped to the ring.
                            float halfHeight = Math.max(1f, view.getHeight() / 2f);
                            float limit = 0.085f * halfHeight;
                            float length = (float) Math.hypot(dx, dy);
                            float kx = dx;
                            float ky = dy;
                            if (length > limit && length > 0f) {
                                kx = kx / length * limit;
                                ky = ky / length * limit;
                            }
                            HudRenderer.knobX = HudRenderer.stickX + kx / halfHeight;
                            HudRenderer.knobY = HudRenderer.stickY - ky / halfHeight;
                        } else if (id == lookPointer) {
                            float dx = event.getX(i) - lookLastX;
                            float dy = event.getY(i) - lookLastY;
                            lookLastX = event.getX(i);
                            lookLastY = event.getY(i);
                            if (Math.abs(dx) + Math.abs(dy) > 4f) lookMoved = true;
                            player.yaw -= dx * 0.22f;
                            player.pitch = clampPitch(player.pitch - dy * 0.22f);
                        }
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP: {
                    long held = System.currentTimeMillis() - lookDownTime;
                    if (!lookMoved && lookPointer == event.getPointerId(0) && lookPointer != -1) {
                        if (held < 250) interact();
                        else placeBlock();
                    }
                    releaseInputs();
                    movePointer = -1;
                    lookPointer = -1;
                    return true;
                }
                case MotionEvent.ACTION_POINTER_UP: {
                    int id = event.getPointerId(event.getActionIndex());
                    if (id == movePointer) {
                        movePointer = -1;
                        player.inputForward = 0f;
                        player.inputStrafe = 0f;
                        player.inputSprint = false;
                    } else if (id == lookPointer) {
                        lookPointer = -1;
                    }
                    return true;
                }
                case MotionEvent.ACTION_CANCEL:
                    releaseInputs();
                    movePointer = -1;
                    lookPointer = -1;
                    return true;
                default:
                    return true;
            }
        }

        private void releaseInputs() {
            player.inputForward = 0f;
            player.inputStrafe = 0f;
            player.inputSprint = false;
            HudRenderer.stickActive = false;
        }
    }

    private static float clampAxis(float value) {
        return value < -1f ? -1f : value > 1f ? 1f : value;
    }
    private static float clampPitch(float value) {
        return value < -89f ? -89f : value > 89f ? 89f : value;
    }

    // ------------------------------------------------------------------ dimensions

    /** Moves the player between the Overworld and the Nether, one eighth of the distance. */
    private void travel() {
        player.portalTicks = 0;
        // The render distance is a setting of the game, not of one level: it used to fall back to
        // six chunks on arrival in the other dimension, because each level kept its own value.
        int viewChunks = world.viewChunks;
        if (world.dimension == World.Dimension.OVERWORLD) {
            world = nether;
            arrive((int) Math.floor(player.x) / 8, (int) Math.floor(player.z) / 8);
            toast("Entered the Nether");
        } else {
            world = overworld;
            arrive((int) Math.floor(player.x) * 8, (int) Math.floor(player.z) * 8);
            toast("Back in the Overworld");
        }
        world.setViewChunks(viewChunks);
        renderer.setWorld(world);
        updateSlotLabel();
    }

    /** Puts the player on solid ground at a target column, building a platform if there is none. */
    private void arrive(int x, int z) {
        world.chunk(x >> 4, z >> 4);
        int startY = world.dimension == World.Dimension.NETHER ? 112 : 250;
        int y = startY;
        for (; y > 6; y--) {
            if (!Blocks.get(world.getBlockId(x, y, z)).solid
                    && !Blocks.get(world.getBlockId(x, y + 1, z)).solid
                    && Blocks.get(world.getBlockId(x, y - 1, z)).solid) {
                break;
            }
        }
        if (y <= 6) {
            y = world.dimension == World.Dimension.NETHER ? 64 : 70;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    world.setBlockId(x + dx, y - 1, z + dz, Blocks.OBSIDIAN.id);
                    world.setBlockId(x + dx, y, z + dz, Blocks.AIR.id);
                    world.setBlockId(x + dx, y + 1, z + dz, Blocks.AIR.id);
                }
            }
        }
        player.x = x + 0.5;
        player.y = y;
        player.z = z + 0.5;
        player.vx = 0;
        player.vy = 0;
        player.vz = 0;
        player.onGround = false;
    }

    // ------------------------------------------------------------------ crafting

    /** Maps a tap on the container screen to a slot and acts on it, as a click does. */
    private void handleCraftTap(float px, float py, View view, boolean shift) {
        float width = Math.max(1f, view.getWidth());
        float height = Math.max(1f, view.getHeight());
        float aspect = width / height;
        float ndcX = (px / width) * 2f - 1f;
        float ndcY = 1f - (py / height) * 2f;

        int slot = world.crafting.hitTest(ndcX, ndcY, aspect);
        world.crafting.cursorX = ndcX;
        world.crafting.cursorY = ndcY;
        if (slot == CraftingScreen.NONE) return;

        ItemStack before = slot == CraftingScreen.OUTPUT ? world.crafting.preview() : null;
        // One click picks a stack up or puts it down, and the output crafts one set of ingredients.
        world.crafting.click(slot, player.inventory, false, shift);
        if (before != null) toast(shift ? "Crafted into the inventory" : "Crafted " + before.name());
        updateSlotLabel();
    }

    @Override
    public void onBackPressed() {
        if (world.crafting.open) {
            world.crafting.close(player.inventory);
            updateSlotLabel();
            return;
        }
        super.onBackPressed();
    }

    // ------------------------------------------------------------------ block interaction

    private World.Hit pick() {
        double yawRad = Math.toRadians(player.yaw);
        double pitchRad = Math.toRadians(player.pitch);
        double cosPitch = Math.cos(pitchRad);
        double dx = -Math.sin(yawRad) * cosPitch;
        double dy = Math.sin(pitchRad);
        double dz = -Math.cos(yawRad) * cosPitch;
        return world.raycast(player.eyeX(), player.eyeY(), player.eyeZ(), dx, dy, dz, 5.5);
    }

    /** A tap uses a redstone control, hits a mob in front of the player, or breaks a block. */
    private void interact() {
        World.Hit hit = pick();
        if (hit != null) {
            Block block = world.getBlock(hit.x, hit.y, hit.z);
            ItemStack held = player.inventory.selectedStack();
            if (held != null && held.item() != null
                    && "flint_and_steel".equals(held.item().key)
                    && block == Blocks.OBSIDIAN) {
                toast(NetherPortal.light(world, hit.x, hit.y, hit.z)
                        ? "Portal lit" : "That frame is not valid");
                return;
            }
            if (held != null && held.item() != null
                    && "flint_and_steel".equals(held.item().key)
                    && (block.shape == BlockShape.CANDLE
                    || block.shape == BlockShape.CANDLE_CAKE)) {
                // A candle is lit with flint and steel; the count and the block stay as they are.
                int lit = block.shape == BlockShape.CANDLE ? 4 : 1;
                int meta = world.getBlockMeta(hit.x, hit.y, hit.z);
                if ((meta & lit) == 0) {
                    world.setBlockMeta(hit.x, hit.y, hit.z, meta | lit);
                    toast("Candle lit");
                    return;
                }
            }
            if (block == Blocks.CRAFTING_TABLE) {
                // Using a crafting table opens the reference's 3x3 container screen.
                world.crafting.open(true);
                return;
            }
            if (block == Blocks.LEVER) {
                int meta = world.getBlockMeta(hit.x, hit.y, hit.z);
                world.setBlockMeta(hit.x, hit.y, hit.z, (meta & 1) == 1 ? 0 : 1);
                world.updateRedstone(hit.x, hit.y, hit.z);
                return;
            }
            if (block.shape == BlockShape.TRAPDOOR || block.shape == BlockShape.FENCE_GATE) {
                // A trapdoor or gate swings on the open bit; the rest of its meta is kept.
                int meta = world.getBlockMeta(hit.x, hit.y, hit.z);
                world.setBlockMeta(hit.x, hit.y, hit.z, meta ^ 1);
                return;
            }
            if (block.shape == BlockShape.DOOR) {
                // Tapping a door swings both halves, the way using it with a hand does.
                world.toggleDoor(hit.x, hit.y, hit.z);
                return;
            }
            if (block.shape == BlockShape.CAKE) {
                // Using a cake eats one slice: two food, and the seventh slice finishes it. The
                // reference cake drops nothing, so this tap never leaves an item behind.
                int bites = world.getBlockMeta(hit.x, hit.y, hit.z) & 7;
                player.food = Math.min(Player.MAX_FOOD, player.food + 2);
                if (bites >= 6) {
                    world.setBlockId(hit.x, hit.y, hit.z, Blocks.AIR.id);
                    toast("Cake finished");
                } else {
                    world.setBlockMeta(hit.x, hit.y, hit.z, bites + 1);
                }
                return;
            }
            if (block.shape == BlockShape.BUTTON) {
                // A wooden button stays on for 30 ticks, stone and blackstone for 20.
                world.pressButton(hit.x, hit.y, hit.z,
                        block.style == TextureStyle.PLANK ? 30 : 20);
                return;
            }
        }
        if (!attackMob()) breakBlock();
    }

    private boolean attackMob() {
        double yawRad = Math.toRadians(player.yaw);
        double pitchRad = Math.toRadians(player.pitch);
        double cosPitch = Math.cos(pitchRad);
        double lookX = -Math.sin(yawRad) * cosPitch;
        double lookY = Math.sin(pitchRad);
        double lookZ = -Math.cos(yawRad) * cosPitch;

        Mob target = null;
        double bestDistance = 3.6;
        for (Mob mob : world.mobs.mobs()) {
            double dx = mob.x - player.eyeX();
            double dy = (mob.y + mob.type.height / 2.0) - player.eyeY();
            double dz = mob.z - player.eyeZ();
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance > bestDistance) continue;
            double facing = (dx * lookX + dy * lookY + dz * lookZ) / Math.max(0.2, distance);
            if (facing < 0.4) continue;
            target = mob;
            bestDistance = distance;
        }
        if (target == null) return false;

        float damage = 1f;
        ItemStack held = player.inventory.selectedStack();
        if (held != null && held.item() != null) {
            damage = Math.max(1f, held.item().attack);
            if (held.item().durability > 0) {
                held.damage++;
                if (held.damage >= held.item().durability) player.inventory.set(player.inventory.selected, null);
            }
        }
        target.damage(damage);
        target.vx += lookX * 5.0;
        target.vz += lookZ * 5.0;
        target.vy += 3.5;
        updateSlotLabel();
        return true;
    }

    private void breakBlock() {
        World.Hit hit = pick();
        if (hit == null) return;
        Block block = world.getBlock(hit.x, hit.y, hit.z);
        if (block.hardness < 0f) {
            toast("That block cannot be broken");
            return;
        }
        int meta = world.getBlockMeta(hit.x, hit.y, hit.z);
        world.setBlockId(hit.x, hit.y, hit.z, Blocks.AIR.id);
        world.updateRedstone(hit.x, hit.y, hit.z);
        // Breaking a block is worth one experience point, as in the reference.
        player.addExperience(1);
        Items.Item drop = block.shape == BlockShape.CAKE ? null : Items.dropFor(block.key);
        // A candle block drops one candle per candle it holds, as its loot table does.
        int count = block.shape == BlockShape.CANDLE ? (meta & 3) + 1 : 1;
        if (drop != null) {
            // The drop pops out of the block and is picked up by walking over it.
            world.mobs.spawnItem(new ItemStack(drop.id, count),
                    hit.x + 0.5, hit.y + 0.3, hit.z + 0.5);
        }
        updateSlotLabel();
    }

    private void placeBlock() {
        ItemStack stack = player.inventory.selectedStack();
        if (stack == null) return;
        Items.Item item = stack.item();
        if (item == null || !item.isBlockItem()) return;
        World.Hit hit = pick();
        if (hit == null) return;
        if (!world.getBlock(hit.placeX, hit.placeY, hit.placeZ).replaceable) return;
        Block target = Blocks.get(item.blockId);
        if (target.isAir()) return;
        if (target.shape == BlockShape.CANDLE) {
            // A candle put on a cake makes the candle cake of its own colour.
            if (world.getBlock(hit.x, hit.y, hit.z).shape == BlockShape.CAKE) {
                Block cake = Blocks.byKey(target.key.replace("_candle", "_candle_cake"));
                if (cake != Blocks.AIR) {
                    world.setBlockId(hit.x, hit.y, hit.z, cake.id);
                    world.setBlockMeta(hit.x, hit.y, hit.z, 0);
                    player.inventory.consumeSelected(1);
                    updateSlotLabel();
                    return;
                }
            }
            // A candle placed against candles of the same colour adds one, up to four in a cell.
            int x = hit.placeX;
            int y = hit.placeY;
            int z = hit.placeZ;
            int candles = -1;
            if (world.getBlock(x, y, z) == target) {
                candles = world.getBlockMeta(x, y, z) & 3;
            } else if (world.getBlock(hit.x, hit.y, hit.z) == target) {
                x = hit.x;
                y = hit.y;
                z = hit.z;
                candles = world.getBlockMeta(x, y, z) & 3;
            }
            if (candles == 3) {
                toast("Four candles is as many as go in a block");
                return;
            }
            world.setBlockId(x, y, z, target.id);
            world.setBlockMeta(x, y, z, candles + 1);
            player.inventory.consumeSelected(1);
            updateSlotLabel();
            return;
        }
        world.setBlockId(hit.placeX, hit.placeY, hit.placeZ, target.id);
        // Stairs face away from the player; a slab goes in the half being looked at.
        // A gate faces the player. A trapdoor takes the half being looked at, and its facing is
        // the side it would swing toward, so the hinge is on the side the player stands.
        int meta = 0;
        if (target.shape == BlockShape.STAIRS) {
            meta = (Math.round(player.yaw / 90f) & 3);
        } else if (target.shape == BlockShape.SLAB) {
            meta = player.pitch < -20f ? 1 : 0;
        } else if (target.shape == BlockShape.FENCE_GATE) {
            meta = ((Math.round(player.yaw / 90f) & 3) << 2);
        } else if (target.shape == BlockShape.TRAPDOOR) {
            int facing = (Math.round(player.yaw / 90f) & 3);
            meta = (facing << 2) | (player.pitch < -20f ? 2 : 0);
        } else if (target.shape == BlockShape.DOOR) {
            // A door is two cells high: the lower half carries the facing, the upper half only
            // marks itself as the top.
            if (!world.getBlock(hit.placeX, hit.placeY + 1, hit.placeZ).replaceable) {
                world.setBlockId(hit.placeX, hit.placeY, hit.placeZ, Blocks.AIR.id);
                toast("A door needs two free blocks");
                return;
            }
            meta = (Math.round(player.yaw / 90f) & 3) << 2;
            world.setBlockId(hit.placeX, hit.placeY + 1, hit.placeZ, target.id);
            world.setBlockMeta(hit.placeX, hit.placeY + 1, hit.placeZ, meta | 2);
        } else if (target.shape == BlockShape.BED) {
            // A bed is two cells long: the foot where it was placed, and the head one cell
            // further in the direction the player faces.
            int facing = Math.round(player.yaw / 90f) & 3;
            int headX = hit.placeX + (facing == 1 ? 1 : facing == 3 ? -1 : 0);
            int headZ = hit.placeZ + (facing == 0 ? -1 : facing == 2 ? 1 : 0);
            if (!world.getBlock(headX, hit.placeY, headZ).replaceable) {
                world.setBlockId(hit.placeX, hit.placeY, hit.placeZ, Blocks.AIR.id);
                toast("A bed needs two free blocks");
                return;
            }
            meta = facing << 2;
            world.setBlockId(headX, hit.placeY, headZ, target.id);
            world.setBlockMeta(headX, hit.placeY, headZ, (facing << 2) | 2);
        } else if (target.shape == BlockShape.BANNER) {
            // A standing banner shows its cloth to the player, so it faces the player.
            meta = Math.round(player.yaw / 90f) & 3;
        } else if (target.shape == BlockShape.BUTTON) {
            // A button sits on the block it was placed against: on its top it lies on the
            // floor, on a side it stands on the wall, facing away from that block.
            if (hit.placeY > hit.y) {
                meta = (Math.round(player.yaw / 90f) & 3) << 1;
            } else {
                int facing;
                if (hit.placeZ < hit.z) facing = 0;
                else if (hit.placeX > hit.x) facing = 1;
                else if (hit.placeZ > hit.z) facing = 2;
                else facing = 3;
                meta = (facing << 1) | 8;
            }
        }
        if (meta != 0) {
            world.setBlockMeta(hit.placeX, hit.placeY, hit.placeZ, meta);
        }
        if (target == Blocks.REDSTONE_WIRE || target == Blocks.REDSTONE_TORCH
                || target == Blocks.REDSTONE_LAMP || target == Blocks.REDSTONE_BLOCK
                || target == Blocks.LEVER || target.shape == BlockShape.BUTTON) {
            world.updateRedstone(hit.placeX, hit.placeY, hit.placeZ);
        }
        player.inventory.consumeSelected(1);
        updateSlotLabel();
    }

    // ------------------------------------------------------------------ commands

    private void showCommandPrompt() {
        EditText input = new EditText(this);
        input.setText("/");
        input.setSelection(input.getText().length());
        new AlertDialog.Builder(this)
                .setTitle("Command")
                .setView(input)
                .setPositiveButton("Run", (dialog, which) -> {
                    String feedback = Commands.run(input.getText().toString(), world, player);
                    toast(feedback);
                    updateSlotLabel();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    // ------------------------------------------------------------------ crash reporting

    /**
     * Shows what the last run recorded. A build that runs on a phone without a debugger has no
     * other channel: the report is a dialog, not a log line, and it is deleted once shown.
     */
    private void reportPreviousRun() {
        String report = Diagnostics.pendingReport(this);
        if (report == null) return;
        Diagnostics.clear(this);
        showReport("Previous run stopped (" + buildName() + ")", report);
    }

    /** The version CI stamped into the APK, so a report names the build it came from. */
    private String buildName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception problem) {
            return "unknown build";
        }
    }

    /** A scrolling dialog, because a stack trace does not fit in a toast. */
    private void showReport(String title, String text) {
        android.widget.TextView view = new android.widget.TextView(this);
        view.setText(text);
        view.setTextSize(11f);
        view.setTypeface(android.graphics.Typeface.MONOSPACE);
        view.setPadding(24, 16, 24, 16);
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(view);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(scroll)
                .setPositiveButton("OK", null)
                .show();
    }

    // ------------------------------------------------------------------ lifecycle

    private static Player spawn(World world) {
        int spawnX = 0;
        int spawnZ = 0;
        // Prefer dry land: walk outward until a column rises above sea level.
        for (int radius = 0; radius < 48; radius++) {
            boolean found = false;
            for (int dx = -radius; dx <= radius && !found; dx++) {
                for (int dz = -radius; dz <= radius && !found; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    if (world.generator().surfaceHeight(dx, dz) >= TerrainGenerator.SEA_LEVEL + 1) {
                        spawnX = dx;
                        spawnZ = dz;
                        found = true;
                    }
                }
            }
            if (found) break;
        }

        int chunkX = spawnX >> 4;
        int chunkZ = spawnZ >> 4;
        for (int cx = -1; cx <= 1; cx++) {
            for (int cz = -1; cz <= 1; cz++) {
                world.chunk(chunkX + cx, chunkZ + cz);
            }
        }

        int y = world.generator().surfaceHeight(spawnX, spawnZ) + 1;        for (int yy = Math.min(318, y + 3); yy > -60; yy--) {
            if (Blocks.get(world.getBlockId(spawnX, yy, spawnZ)).solid) {
                y = yy + 1;
                break;
            }
        }
        Player created = new Player(spawnX + 0.5, y + 0.05, spawnZ + 0.5, 0f);
        created.moveToSurface(world);
        created.setSpawn(created.x, created.y, created.z);
        return created;
    }
    private static void giveStartKit(Player player) {
        set(player, 0, "iron_pickaxe", 1);
        set(player, 1, "iron_axe", 1);
        set(player, 2, "iron_shovel", 1);
        set(player, 3, "stone", 64);
        set(player, 4, "oak_planks", 64);
        set(player, 5, "dirt", 32);
        set(player, 6, "torch", 64);
        set(player, 7, "flint_and_steel", 1);
        set(player, 8, "obsidian", 16);
    }

    private static void set(Player player, int slot, String key, int count) {
        Items.Item item = Items.byKey(key);
        if (item == null) return;
        player.inventory.set(slot, new ItemStack(item.id, count));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (surface != null) surface.onResume();
    }

    @Override
    protected void onPause() {
        if (surface != null) surface.onPause();
        // The loop stopped on purpose, so the heartbeat file must not read as a crash next time.
        Diagnostics.stoppedCleanly();
        final World savedWorld = world;
        final Player savedPlayer = player;
        Thread writer = new Thread(() -> {
            try {
                storage.save(savedWorld, savedPlayer);
            } catch (RuntimeException ignored) {
                // Saving is best effort while the app is going to the background.
            }
        }, "opencraft-save");
        writer.setDaemon(true);
        writer.start();
        super.onPause();
    }
}
