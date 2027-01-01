package com.omori.omorimod.stairs;

import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HeadspaceBlocks;
import com.omori.omorimod.headspace.HsWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/**
 * What comes after STRANGER (the user, 2026-12-31): down from the RECITAL STAGE into its hall, a KEY at the hall's far end,
 * and past it the RED HANDS making a staircase that goes up through layers of BLACK SPACE. As OMORI goes up out of the
 * CHURCH OF SOMETHING ("esta escena hace referencia a eso": OmoriSource maps 456 and 496, NEIGHBORS PATH: the same climb
 * again and again, white between one and the next, and behind it another of BLACK SPACE's pictures with another of its
 * songs), but in one flight, never put back at its foot; and at its top white, and "Mari?" in it (headspace/ByYourSide).
 *
 * <p>Here is where it all is, the same for the server (stairs/HandStairsStory) as for the clients (client/stairs): a hand a
 * block deep, two of them a tread ({@link #TREAD}), level, and a whole block up from one tread to the next (the user,
 * 2027-01-01: "deben estar rectas y colocarse en forma de peldaños ya que actualmente son una rampa"), as wide as one of
 * OMORI's tiles, on from the carpet's end (south, z). The hall's own floor, chairs and steps are its map's
 * (tools/church/Recital.java).
 */
public final class HandStairs {

    /** The RECITAL STAGE's map; the tile past its last row the staircase goes on from: its carpet's middle one. */
    public static final int MAP = Headspace.RECITAL_STAGE, FOOT_X = 14;
    /** The stage's front (the hall's first row), open between its curtain's drapes: these columns. */
    public static final int FRONT_ROW = 13, FRONT_X0 = 10, FRONT_X1 = 18;
    /** The curtain's own columns, and the stage's: as far as its front goes. */
    private static final int STAGE_X0 = 8, STAGE_X1 = 20;
    /** Where the KEY floats (tiles: on the carpet, near its end), and how near it is taken (blocks), as BLACK SPACE's are. */
    public static final double KEY_X = 14.5, KEY_Y = 74.5, KEY_REACH = 1.8;
    /** How high over the floor its middle is (blocks). */
    public static final double KEY_HEIGHT = 1.45;

    /** How many of BLACK SPACE's layers it goes through: the hall's own dark, then OMORI's seven. */
    public static final int LAYERS = 8;
    /** The steps in the hall's own dark, and in each of the others. */
    public static final int FIRST = 34, EACH = 44;
    /** From this step on it is up. And how many steps there are: on into the white that comes. */
    public static final int TOP = FIRST + (LAYERS - 1) * EACH - 4, STEPS = TOP + 26;
    /** A tread is so many hands, side by side and level; and so high over the one before it (blocks). */
    public static final int TREAD = 2, RISE = 1;
    /** How much higher than anyone else one steps on it, and on the floor this near its foot (blocks): a whole rise. */
    public static final double STEPS_HIGHER = 0.5, FOOT_NEAR = 6;
    /** Its walls, over each step. */
    private static final int WALLS = 5;

    /** What someone has of all this: STRANGER beaten (the way down open to them), and the KEY (the way up). */
    public record State(boolean beaten, boolean key) {
        public static final State NOTHING = new State(false, false);
    }

    /** This client's player's (client/stairs/HandStairsClient). */
    public static State client = State.NOTHING;

    private HandStairs() {
    }

    /** What that player has: to the server, its own; to a client, what it was told of its player. */
    public static State has(Player player) {
        return player instanceof ServerPlayer server ? HandStairsStory.has(server) : client;
    }

    // ---------------------------------------------------------------- where

    private static HsWorld.Placement at() {
        return HsWorld.placement(MAP);
    }

    /** The hall's floor (y). */
    public static double floor() {
        return at().y() + 1;
    }

    /** Where its first step begins (z), and its middle (x). */
    public static int foot() {
        return at().blockZ(Headspace.map(MAP).height);
    }

    public static double middle() {
        return at().blockX(FOOT_X) + 1;
    }

    /** The KEY's middle. */
    public static Vec3 key() {
        return new Vec3(at().blockX(0) + 2 * KEY_X, floor() + KEY_HEIGHT, at().blockZ(0) + 2 * KEY_Y);
    }

    /** A step's top (y): that of its tread. */
    public static double top(int step) {
        return floor() + RISE * (step / TREAD + 1);
    }

    /** The middle of a step's top. */
    public static Vec3 on(int step) {
        return new Vec3(middle(), top(step), foot() + step + 0.5);
    }

    /** The step someone there is over (or beside: as far as its hands come from), or -1: not on it. */
    public static int step(Vec3 at) {
        int step = Mth.floor(at.z - foot());
        return step >= 0 && step < STEPS && Math.abs(at.x - middle()) < 6 ? step : -1;
    }

    /** Whether the staircase is climbed from there: on it, or right before its foot. */
    public static boolean climbing(Vec3 at) {
        return at.z > foot() - FOOT_NEAR && Math.abs(at.x - middle()) < 6 && at.z < foot() + STEPS;
    }

    /** The layer a step is in: 0 the hall's own dark, 1 to 7 OMORI's. */
    public static int layer(int step) {
        return step < FIRST ? 0 : Math.min(LAYERS - 1, 1 + (step - FIRST) / EACH);
    }

    /** The first step of a layer. */
    public static int first(int layer) {
        return layer <= 0 ? 0 : FIRST + (layer - 1) * EACH;
    }

    // ---------------------------------------------------------------- its blocks

    /** Whether that tile round its map is where it goes on from (no wall there: headspace/Headspace). */
    public static boolean opens(int map, int tx, int ty) {
        return map == MAP && tx == FOOT_X && ty == Headspace.map(MAP).height;
    }

    /**
     * With its map's blocks: the stage's front shut, as high as its walls are, to whoever has STRANGER still to beat (its
     * drapes, to all); and the staircase's foot, to whoever has not the KEY.
     */
    public static void place(Map<BlockPos, BlockState> blocks, HsWorld.Placement at) {
        Block gate = HeadspaceBlocks.HALL_GATE.get();
        for (int x = at.blockX(STAGE_X0); x < at.blockX(STAGE_X1 + 1); x++) {
            boolean open = x >= at.blockX(FRONT_X0) && x < at.blockX(FRONT_X1 + 1);
            for (int y = 3; y < 3 + Headspace.WALL_HEIGHT; y++) {
                blocks.put(new BlockPos(x, y, at.blockZ(FRONT_ROW)), gate.defaultBlockState()
                        .setValue(HallGateBlock.WAY, open ? HallGateBlock.Way.STAGE : HallGateBlock.Way.DRAPES));
            }
        }
        for (int x = at.blockX(FOOT_X); x < at.blockX(FOOT_X + 1); x++) {
            for (int y = 1; y < 1 + WALLS; y++) {
                blocks.put(new BlockPos(x, y, foot() - 1), gate.defaultBlockState().setValue(HallGateBlock.WAY, HallGateBlock.Way.STAIRS));
            }
        }
    }

    /** Whether a way is open to that player (anyone else a client sees goes where the server has them go). */
    public static boolean open(Player player, HallGateBlock.Way way) {
        if (player.level().isClientSide() && !player.isLocalPlayer()) {
            return true;
        }
        State has = has(player);
        return switch (way) {
            case STAGE -> has.beaten();
            case STAIRS -> has.key();
            case DRAPES -> false;
        };
    }

    /** Its steps from one to another laid out where they are not: each a hand's (unseen), level with its tread's other, walls along both sides, one at its end. */
    static void lay(ServerLevel level, int from, int to) {
        BlockState wall = HeadspaceBlocks.WALL.get().defaultBlockState(), hand = HeadspaceBlocks.HAND_STEP.get().defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        int x0 = at().blockX(FOOT_X), y0 = Mth.floor(floor()), z0 = foot();
        for (int step = Math.max(0, from); step < Math.min(STEPS + 1, to); step++) {
            int y = y0 + RISE * (step / TREAD), z = z0 + step;
            boolean end = step == STEPS;
            for (int x = x0 - 1; x <= x0 + 2; x++) {
                boolean side = x == x0 - 1 || x == x0 + 2;
                for (int up = side || end ? -1 : 0; up < WALLS; up++) {
                    set(level, x, y + up, z, side || end ? wall : up == 0 ? hand : air);
                }
            }
        }
    }

    private static void set(ServerLevel level, int x, int y, int z, BlockState state) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!level.getBlockState(pos).equals(state)) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
    }
}
