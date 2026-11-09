package com.omori.omorimod.abyss;

import com.omori.omorimod.charm.Charms;
import com.omori.omorimod.deepwell.DeepWellBlocks;
import com.omori.omorimod.melon.WatermelonBlocks;
import com.omori.omorimod.melon.WatermelonLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * THE ABYSS built out of its layout (AbyssLayout), once (TheAbyss's saved data says which way it was built; a newer way:
 * built again, what stood there cleared first):
 * <ul>
 * <li>each floor's islands: its floor blocks on top (giving that floor's light), rock under them;</li>
 * <li>round every island, unseen walls (DeepWellBlocks.WALL: nobody walks off into the dark, as nobody can in OMORI);</li>
 * <li>its ladders: a shaft through the floor above, a post of rock beside it from the floor below to over the floor above,
 * the pink ladder up it all the way;</li>
 * <li>LOWER 4's whirlpools, its walls of rock (bones hang on them), every WATERMELON (blue: a CHARM's; green: a thing's);</li>
 * <li>ABBI'S LAIR: a hall of static, its floor black.</li>
 * </ul>
 */
public final class AbyssBuilder {

    /** The way it is built now. */
    public static final int VERSION = 2;
    /** How tall the unseen walls round its islands stand (blocks over the floor). */
    private static final int WALL_UP = 3;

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
        int x0 = AbyssLayout.MIN_X - 4, x1 = Math.max(AbyssLayout.MAX_X, AbyssLayout.LAIR_X1 + 2) + 4;
        int z0 = AbyssLayout.MIN_Z - 4, z1 = Math.max(AbyssLayout.MAX_Z, AbyssLayout.LAIR_Z1 + 2) + 4;
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        // (Anything built another way before: gone.)
        if (TheAbyss.built(level.getServer()) > 0) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    for (int y = AbyssLayout.Floor.FINAL.y - 4; y < AbyssLayout.Floor.ENTRANCE.y + 8; y++) {
                        if (!level.getBlockState(p.set(x, y, z)).isAir()) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                        }
                    }
                }
            }
        }
        BlockState wall = DeepWellBlocks.WALL.get().defaultBlockState();
        BlockState rock = AbyssBlocks.ROCK.get().defaultBlockState();
        for (AbyssLayout.Floor floor : AbyssLayout.Floor.values()) {
            if (floor == AbyssLayout.Floor.FINAL) {
                continue;
            }
            BlockState top = AbyssBlocks.FLOOR.get().defaultBlockState().setValue(AbyssBlocks.LIGHT, floor.light);
            for (int x = AbyssLayout.MIN_X; x <= AbyssLayout.MAX_X; x++) {
                for (int z = AbyssLayout.MIN_Z; z <= AbyssLayout.MAX_Z; z++) {
                    if (!AbyssLayout.floorAt(floor, x, z)) {
                        continue;
                    }
                    level.setBlock(p.set(x, floor.y, z), top, 2 | 16);
                    for (int d = 1; d < AbyssLayout.THICK; d++) {
                        level.setBlock(p.set(x, floor.y - d, z), rock, 2 | 16);
                    }
                }
            }
            // Unseen walls round it, but not over a ladder's shaft through it.
            for (int x = AbyssLayout.MIN_X - 1; x <= AbyssLayout.MAX_X + 1; x++) {
                for (int z = AbyssLayout.MIN_Z - 1; z <= AbyssLayout.MAX_Z + 1; z++) {
                    if (AbyssLayout.floorAt(floor, x, z) || shaft(floor, x, z) || !nextToFloor(floor, x, z)) {
                        continue;
                    }
                    for (int y = 1; y <= WALL_UP; y++) {
                        level.setBlock(p.set(x, floor.y + y, z), wall, 2 | 16);
                    }
                }
            }
        }
        // ABBI'S LAIR.
        int fy = AbyssLayout.Floor.FINAL.y;
        BlockState black = AbyssBlocks.BLACK.get().defaultBlockState(), noise = AbyssBlocks.STATIC.get().defaultBlockState();
        for (int x = AbyssLayout.LAIR_X0 - 1; x <= AbyssLayout.LAIR_X1 + 1; x++) {
            for (int z = AbyssLayout.LAIR_Z0 - 1; z <= AbyssLayout.LAIR_Z1 + 1; z++) {
                boolean edge = x < AbyssLayout.LAIR_X0 || x > AbyssLayout.LAIR_X1 || z < AbyssLayout.LAIR_Z0 || z > AbyssLayout.LAIR_Z1;
                level.setBlock(p.set(x, fy, z), edge ? noise : black, 2 | 16);
                level.setBlock(p.set(x, fy - 1, z), black, 2 | 16);
                if (edge) {
                    for (int y = 1; y <= AbyssLayout.LAIR_TALL; y++) {
                        level.setBlock(p.set(x, fy + y, z), noise, 2 | 16);
                    }
                }
            }
        }
        // LOWER 4's walls of rock.
        for (AbyssLayout.Wall w : AbyssLayout.WALLS) {
            int n = Math.max(Math.abs(w.x1() - w.x0()), Math.abs(w.z1() - w.z0()));
            for (int i = 0; i <= n; i++) {
                int x = w.x0() + (n == 0 ? 0 : (w.x1() - w.x0()) * i / n), z = w.z0() + (n == 0 ? 0 : (w.z1() - w.z0()) * i / n);
                for (int y = 1; y <= w.tall(); y++) {
                    level.setBlock(p.set(x, w.floor().y + y, z), rock, 2 | 16);
                }
            }
        }
        // The ladders: the post first (what each ladder hangs on), then the ladder.
        for (AbyssLayout.Ladder l : AbyssLayout.LADDERS) {
            int from = l.lower().y + 1, to = l.upper().y + 2;
            for (int y = from; y <= to; y++) {
                level.setBlock(p.set(l.x(), y, l.z() + 1), rock, 2 | 16);
            }
            BlockState ladder = AbyssBlocks.LADDER.get().defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
            for (int y = from; y <= to; y++) {
                level.setBlock(p.set(l.x(), y, l.z()), ladder, 2 | 16);
            }
        }
        // LOWER 4's whirlpools.
        int wy = AbyssLayout.Floor.LOWER_4.y;
        for (AbyssLayout.Whirlpool w : AbyssLayout.WHIRLPOOLS) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    level.setBlock(p.set(w.x() + dx, wy, w.z() + dz),
                            AbyssBlocks.WHIRLPOOL.get().defaultBlockState().setValue(AbyssBlocks.Whirlpool.PART, (dz + 1) * 3 + dx + 1), 2 | 16);
                    for (int d = 1; d < AbyssLayout.THICK; d++) {
                        level.setBlock(p.set(w.x() + dx, wy - d, w.z() + dz), rock, 2 | 16);
                    }
                    for (int y = 1; y <= WALL_UP; y++) {
                        if (level.getBlockState(p.set(w.x() + dx, wy + y, w.z() + dz)).is(DeepWellBlocks.WALL.get())) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                        }
                    }
                }
            }
        }
        // Its WATERMELONS (OMORI's third stage, as the DEEP WELL's round it).
        for (AbyssLayout.Melon m : AbyssLayout.MELONS) {
            boolean charm = Charms.get(m.item()) != null;
            int stage = WatermelonLoot.Stage.THREE.ordinal();
            level.setBlock(p.set(m.x(), m.floor().y + 1, m.z()), (charm ? WatermelonBlocks.CHARM_WATERMELONS : WatermelonBlocks.WATERMELONS)
                    .get(stage).get().defaultBlockState(), 2 | 16);
        }
    }

    /** Whether (x, z) is a ladder's shaft through that floor. */
    private static boolean shaft(AbyssLayout.Floor floor, int x, int z) {
        for (AbyssLayout.Ladder l : AbyssLayout.LADDERS) {
            if (l.upper() == floor && l.x() == x && l.z() == z) {
                return true;
            }
        }
        return false;
    }

    private static boolean nextToFloor(AbyssLayout.Floor floor, int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && AbyssLayout.floorAt(floor, x + dx, z + dz)) {
                    return true;
                }
            }
        }
        return false;
    }
}
