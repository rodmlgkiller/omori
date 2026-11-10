package com.omori.omorimod.abyss;

import com.omori.omorimod.charm.Charms;
import com.omori.omorimod.deepwell.DeepWellBlocks;
import com.omori.omorimod.melon.WatermelonBlocks;
import com.omori.omorimod.melon.WatermelonLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * THE ABYSS built out of OMORI's own maps of it (AbyssLayout), once (TheAbyss's saved data says which way it was built; a
 * newer way: built again, what stood there cleared first, TheAbyss.renew):
 * <ul>
 * <li>each floor a cave: floor blocks wherever OMORI draws floor (giving light; their ground is drawn on them:
 * client/AbyssClient), rock under them, air over them as tall as its roof goes there (AbyssLayout.ceiling), its roof of
 * rock over that, walls of rock all round (OMORI's dark purple spikes);</li>
 * <li>its ladders: down, a hole through the floor where OMORI draws one, dark all the way down (its ladder down it is
 * drawn: client/AbyssClient; whoever steps into it goes down a floor); up, in its niche in the wall, a shaft up through
 * the roof over it (black inside);</li>
 * <li>its rays of light: a hole in the roof (the light itself is drawn);</li>
 * <li>LOWER 4's whirlpools, its rocks (unseen walls where each stands), every WATERMELON (blue: a CHARM's; green: a
 * thing's);</li>
 * <li>ABBI'S LAIR: a long tall hall, its floor black, its walls and roof unseen (OMORI's static is drawn there); while
 * ABBI is there, lying across it from wall to wall, an unseen wall in front of her from floor to roof: nobody gets past her
 * ({@link #barrier}).</li>
 * </ul>
 */
public final class AbyssBuilder {

    /** The way it is built now. */
    public static final int VERSION = 5;
    /** How far up the walls of a cave go over its floor (over its highest roof). */
    private static final int WALL_UP = AbyssLayout.HIGH + 2;
    /** All it has ever been built in (blocks: x, z, y from and to): cleared before it is built again. */
    private static final int CLEAR_X0 = -48, CLEAR_X1 = 176, CLEAR_Z0 = -60, CLEAR_Z1 = 144, CLEAR_Y0 = 56, CLEAR_Y1 = 236;

    private AbyssBuilder() {
    }

    /** Built, if it isn't yet (or was another way). */
    public static void ensure(ServerLevel level) {
        if (TheAbyss.built(level.getServer()) >= VERSION) {
            return;
        }
        build(level);
        TheAbyss.setBuilt(level.getServer(), VERSION);
    }

    public static void build(ServerLevel level) {
        for (int cx = CLEAR_X0 >> 4; cx <= CLEAR_X1 >> 4; cx++) {
            for (int cz = CLEAR_Z0 >> 4; cz <= CLEAR_Z1 >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        // (Anything built before: gone. Chunk by chunk, only where something is.)
        if (TheAbyss.built(level.getServer()) > 0) {
            for (int cx = CLEAR_X0 >> 4; cx <= CLEAR_X1 >> 4; cx++) {
                for (int cz = CLEAR_Z0 >> 4; cz <= CLEAR_Z1 >> 4; cz++) {
                    net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunk(cx, cz);
                    for (int sy = CLEAR_Y0 >> 4; sy <= CLEAR_Y1 >> 4; sy++) {
                        int index = chunk.getSectionIndexFromSectionY(sy);
                        if (index < 0 || index >= chunk.getSectionsCount() || chunk.getSection(index).hasOnlyAir()) {
                            continue;
                        }
                        for (int x = Math.max(cx << 4, CLEAR_X0); x <= Math.min((cx << 4) + 15, CLEAR_X1); x++) {
                            for (int z = Math.max(cz << 4, CLEAR_Z0); z <= Math.min((cz << 4) + 15, CLEAR_Z1); z++) {
                                for (int y = Math.max(sy << 4, CLEAR_Y0); y <= Math.min((sy << 4) + 15, CLEAR_Y1); y++) {
                                    if (!level.getBlockState(p.set(x, y, z)).isAir()) {
                                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        BlockState black = AbyssBlocks.BLACK.get().defaultBlockState(), unseen = DeepWellBlocks.WALL.get().defaultBlockState();
        for (AbyssLayout.Floor floor : AbyssLayout.Floor.values()) {
            if (floor == AbyssLayout.Floor.FINAL) {
                continue;
            }
            AbyssLayout.FloorMap map = floor.map();
            int y = floor.y;
            BlockState top = AbyssBlocks.FLOOR.get().defaultBlockState().setValue(AbyssBlocks.LIGHT, 15);
            for (int x = -1; x <= map.w * AbyssLayout.SCALE; x++) {
                for (int z = -1; z <= map.h * AbyssLayout.SCALE; z++) {
                    byte cell = map.cell(x, z);
                    if (cell != AbyssLayout.SOLID) {
                        level.setBlock(p.set(x, y, z), cell == AbyssLayout.FLOOR ? top : black, 2 | 16);
                        for (int d = 1; d < AbyssLayout.THICK; d++) {
                            level.setBlock(p.set(x, y - d, z), AbyssBlocks.Rock.at(x, y - d, z), 2 | 16);
                        }
                        for (int d = AbyssLayout.ceiling(floor, x, z) + 1; d <= WALL_UP; d++) {
                            level.setBlock(p.set(x, y + d, z), AbyssBlocks.Rock.at(x, y + d, z), 2 | 16);
                        }
                    } else if (AbyssLayout.wallAt(floor, x, z)) {
                        for (int d = -(AbyssLayout.THICK - 1); d <= WALL_UP; d++) {
                            level.setBlock(p.set(x, y + d, z), AbyssBlocks.Rock.at(x, y + d, z), 2 | 16);
                        }
                    }
                }
            }
            // Its ways: a ladder's hole down, a ladder up in its niche (a shaft over it, black inside), a whirlpool.
            for (AbyssLayout.Transfer t : map.transfers) {
                if (t.kind() == AbyssLayout.Transfer.Kind.HOLE) {
                    hole(level, floor, t, black);
                    continue;
                }
                java.util.List<int[]> columns = new java.util.ArrayList<>();
                for (int q = 0; q < 4; q++) {
                    int x = t.x() * AbyssLayout.SCALE + (q & 1), z = t.y() * AbyssLayout.SCALE + (q >> 1);
                    if (!AbyssLayout.floorAt(floor, x, z)) {
                        continue;
                    }
                    if (t.kind() == AbyssLayout.Transfer.Kind.POOL) {
                        level.setBlock(p.set(x, y, z), AbyssBlocks.WHIRLPOOL.get().defaultBlockState(), 2 | 16);
                    } else {
                        columns.add(new int[]{x, z});
                    }
                }
                if (!columns.isEmpty()) {
                    shaft(level, floor, columns, black);
                    for (int[] c : columns) {
                        level.setBlock(p.set(c[0], y + 1, c[1]), AbyssBlocks.LADDER.get().defaultBlockState(), 2 | 16);
                        level.setBlock(p.set(c[0], y + 2, c[1]), AbyssBlocks.LADDER.get().defaultBlockState(), 2 | 16);
                    }
                }
            }
            // Its rays of light's holes (over the four blocks each falls between).
            for (AbyssLayout.Light light : map.lights) {
                java.util.List<int[]> columns = new java.util.ArrayList<>();
                for (int q = 0; q < 4; q++) {
                    columns.add(new int[]{(int) light.x() - 1 + (q & 1), (int) light.z() - 1 + (q >> 1)});
                }
                shaft(level, floor, columns, null);
            }
            // Its rocks: nobody walks through where one stands.
            for (AbyssLayout.Rock rock : map.rocks) {
                for (int q = 0; q < 4; q++) {
                    int x = rock.x() * AbyssLayout.SCALE + (q & 1), z = rock.y() * AbyssLayout.SCALE + (q >> 1);
                    if (AbyssLayout.floorAt(floor, x, z)) {
                        level.setBlock(p.set(x, y + 1, z), unseen, 2 | 16);
                        level.setBlock(p.set(x, y + 2, z), unseen, 2 | 16);
                    }
                }
            }
            // Its WATERMELONS (OMORI's third stage, as the DEEP WELL's round it).
            for (AbyssLayout.Melon m : map.melons) {
                boolean charm = Charms.get(m.item()) != null;
                int stage = WatermelonLoot.Stage.THREE.ordinal();
                int[] at = AbyssLayout.melonBlock(m);
                level.setBlock(p.set(at[0], y + 1, at[1]), (charm ? WatermelonBlocks.CHARM_WATERMELONS : WatermelonBlocks.WATERMELONS)
                        .get(stage).get().defaultBlockState(), 2 | 16);
            }
        }
        // ABBI'S LAIR: its floor black, its walls and roof unseen (giving its light); her ladder up its north wall.
        int fy = AbyssLayout.Floor.FINAL.y;
        BlockState shell = AbyssBlocks.SHELL.get().defaultBlockState();
        for (int x = AbyssLayout.LAIR_X0 - 1; x <= AbyssLayout.LAIR_X1 + 1; x++) {
            for (int z = AbyssLayout.LAIR_Z0 - 1; z <= AbyssLayout.LAIR_Z1 + 1; z++) {
                boolean edge = x < AbyssLayout.LAIR_X0 || x > AbyssLayout.LAIR_X1 || z < AbyssLayout.LAIR_Z0 || z > AbyssLayout.LAIR_Z1;
                level.setBlock(p.set(x, fy, z), black, 2 | 16);
                level.setBlock(p.set(x, fy - 1, z), black, 2 | 16);
                for (int y = 1; y <= AbyssLayout.LAIR_TALL + 1; y++) {
                    if (edge || y == AbyssLayout.LAIR_TALL + 1) {
                        level.setBlock(p.set(x, fy + y, z), shell, 2 | 16);
                    }
                }
            }
        }
        for (int x = AbyssLayout.LAIR_LADDER_X; x < AbyssLayout.LAIR_LADDER_X + AbyssLayout.SCALE; x++) {
            for (int y = 1; y <= 2; y++) {
                level.setBlock(p.set(x, fy + y, AbyssLayout.LAIR_Z0), AbyssBlocks.LADDER.get().defaultBlockState(), 2 | 16);
            }
        }
    }

    /**
     * A ladder's hole down through a floor (its tile's four blocks): at the floor's own height a rim of floor all round
     * it (AbyssBlocks.HOLE_RIM: the hole itself in the middle, as OMORI draws one in its tile), open from there down
     * AbyssLayout.HOLE_DEEP blocks (what fills it is unseen and gone down slowly, as down a ladder:
     * AbyssBlocks.LADDER_HOLE; whoever is in it goes down a floor, TheAbyss), black all round it and under it.
     */
    private static void hole(ServerLevel level, AbyssLayout.Floor floor, AbyssLayout.Transfer t, BlockState black) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int x0 = t.x() * AbyssLayout.SCALE, z0 = t.y() * AbyssLayout.SCALE, y = floor.y;
        BlockState inside = AbyssBlocks.LADDER_HOLE.get().defaultBlockState();
        for (int x = x0 - 1; x <= x0 + AbyssLayout.SCALE; x++) {
            for (int z = z0 - 1; z <= z0 + AbyssLayout.SCALE; z++) {
                boolean in = x >= x0 && x < x0 + AbyssLayout.SCALE && z >= z0 && z < z0 + AbyssLayout.SCALE;
                for (int d = in ? 0 : 1; d <= AbyssLayout.HOLE_DEEP; d++) {
                    level.setBlock(p.set(x, y - d, z), !in || d == AbyssLayout.HOLE_DEEP ? black : d == 0 ? AbyssBlocks.HoleRim.at(x, z) : inside, 2 | 16);
                }
            }
        }
    }

    /**
     * The unseen wall in front of ABBI, across her lair from wall to wall and from its floor to its roof: there while she
     * is (asleep, fought, beaten, forgiven), gone once she is (AbyssSpawns looks after it).
     */
    public static void barrier(ServerLevel level, boolean there) {
        across(level, AbbiEntity.BARRIER_X, there);
    }

    /**
     * ABBI's wall of TENTACLES behind whoever fights her (they are drawn: client/AbbiRenderer), across her lair from wall to
     * wall and from its floor to its roof, unseen and solid: there while she fights (nobody gets out: the user's), gone
     * otherwise (AbbiEntity puts it up and takes it down; AbyssSpawns looks after it).
     */
    public static void cage(ServerLevel level, boolean there) {
        across(level, AbbiEntity.CAGE_X, there);
    }

    /** An unseen wall across ABBI's lair at that x, from wall to wall and floor to roof: there, or not. */
    private static void across(ServerLevel level, int x, boolean there) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState want = there ? DeepWellBlocks.WALL.get().defaultBlockState() : Blocks.AIR.defaultBlockState();
        int fy = AbyssLayout.Floor.FINAL.y;
        for (int z = AbyssLayout.LAIR_Z0; z <= AbyssLayout.LAIR_Z1; z++) {
            if (!level.hasChunk(x >> 4, z >> 4)) {
                continue;
            }
            for (int y = 1; y <= AbyssLayout.LAIR_TALL; y++) {
                if (level.getBlockState(p.set(x, fy + y, z)) != want) {
                    level.setBlock(p, want, 2 | 16);
                }
            }
        }
    }

    /**
     * A hole up through the roof over those blocks (x, z) of a floor, up to AbyssLayout.SHAFT_TOP over it: air from each
     * one's roof up; round them, from there up, {@code lining} (null: rock); rock over the top.
     */
    private static void shaft(ServerLevel level, AbyssLayout.Floor floor, java.util.List<int[]> columns, BlockState lining) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int top = floor.y + AbyssLayout.SHAFT_TOP;
        for (int[] c : columns) {
            int roof = floor.y + AbyssLayout.ceiling(floor, c[0], c[1]) + 1;
            for (int y = roof; y < top; y++) {
                level.setBlock(p.set(c[0], y, c[1]), Blocks.AIR.defaultBlockState(), 2 | 16);
            }
            level.setBlock(p.set(c[0], top, c[1]), AbyssBlocks.Rock.at(c[0], top, c[1]), 2 | 16);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int x = c[0] + dx, z = c[1] + dz;
                    if (columns.stream().anyMatch(o -> o[0] == x && o[1] == z)) {
                        continue;
                    }
                    // (From over its own air up, if it is open there; all of it, a wall's.)
                    int from = Math.max(roof, AbyssLayout.openAt(floor, x, z) ? floor.y + AbyssLayout.ceiling(floor, x, z) + 1 : floor.y + 1);
                    for (int y = from; y < top; y++) {
                        level.setBlock(p.set(x, y, z), lining != null ? lining : AbyssBlocks.Rock.at(x, y, z), 2 | 16);
                    }
                }
            }
        }
    }
}
