package com.omori.omorimod.headspace;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Where PYREFLY FOREST's train tracks end (map 160, north: in OMORI, on to PYREFLY TO SWEETHEART, not here) they go on
 * over the void on a glitched bridge (client/GlitchBridgeClient draws it), broken off at its end; past the break, on what
 * is left of it, DADDY LONG LEGS stands with his back to whoever comes. Its blocks (unseen, as all of the Vast Forest's):
 * its deck's floor, walls along its sides and across its end; the map's way north (to the map not here) taken off
 * (HsMap), its edge there open onto it.
 */
public final class GlitchBridge {

    /** The map it goes on from, north. */
    public static final int MAP = 160;
    /** The tiles of its north row it goes on from (the tracks' way north). */
    public static final int TX0 = 20, TX1 = 22;
    /** Blocks from the map's x 0: the rails' middle; its deck's first and last; its walls'. */
    public static final float MIDDLE = 43;
    public static final int DECK_X0 = 41, DECK_X1 = 44, WALL_W = 40, WALL_E = 45;
    /** How far its deck goes north of the map (blocks), to where it is broken off. */
    public static final int LENGTH = 24;
    /** Where DADDY LONG LEGS stands: blocks past the break (on what is left of it beyond). */
    public static final float DADDY_PAST = 4.5F;

    private GlitchBridge() {
    }

    /** Whether that tile of that map's edge row (north of it: ty -1) is where it goes on: no wall there. */
    public static boolean opens(int id, int tx, int ty) {
        return id == MAP && ty == -1 && tx >= TX0 && tx <= TX1;
    }

    /** Where its blocks start: the map's x 0, its north edge (z of tile 0), its ground's block (y). */
    private static int[] origin() {
        HsWorld.Placement at = HsWorld.placement(MAP);
        return new int[]{at.blockX(0), at.blockZ(0), at.y() + 2 * Headspace.map(MAP).level(TX0 + 1, 0)};
    }

    /** Where DADDY LONG LEGS stands (his feet). */
    public static Vec3 daddy() {
        int[] o = origin();
        return new Vec3(o[0] + MIDDLE, o[2] + 1, o[1] - LENGTH - DADDY_PAST);
    }

    /**
     * Whether a place is on it or round it (as far as its pieces drift past its break): PYREFLY FOREST's, though on none
     * of its maps.
     */
    public static boolean near(Vec3 at) {
        int[] o = origin();
        return at.x > o[0] + WALL_W - 12 && at.x < o[0] + WALL_E + 13 && at.z < o[1] + 0.5 && at.z > o[1] - LENGTH - 40;
    }

    /** Where its deck's floor is walked on: the rails' middle, {@code along} blocks north of the map's edge. */
    public static Vec3 deck(float along) {
        int[] o = origin();
        return new Vec3(o[0] + MIDDLE, o[2] + 1, o[1] - along);
    }

    /** Laid out with its map (Headspace.ensure): its deck's floor, its side walls, the wall across its broken end. */
    public static void place(ServerLevel level, int id) {
        if (id != MAP || level.dimension() != Headspace.LEVEL) {
            return;
        }
        int[] o = origin();
        int x0 = o[0], z0 = o[1], ground = o[2];
        BlockState floor = HeadspaceBlocks.FLOOR.get().defaultBlockState(), wall = HeadspaceBlocks.WALL.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int along = 1; along <= LENGTH + 1; along++) {
            int z = z0 - along;
            boolean end = along == LENGTH + 1;
            for (int x = x0 + WALL_W; x <= x0 + WALL_E; x++) {
                boolean side = x == x0 + WALL_W || x == x0 + WALL_E;
                set(level, x, ground, z, floor);
                for (int y = ground + 1; y <= ground + Headspace.WALL_HEIGHT; y++) {
                    set(level, x, y, z, side || end ? wall : air);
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
