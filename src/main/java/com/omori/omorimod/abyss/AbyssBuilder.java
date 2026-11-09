package com.omori.omorimod.abyss;

import com.omori.omorimod.charm.Charms;
import com.omori.omorimod.melon.WatermelonBlocks;
import com.omori.omorimod.melon.WatermelonLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * THE ABYSS built out of its layout (AbyssLayout), once (TheAbyss's saved data says which way it was built; a newer way:
 * built again, what stood there cleared first):
 * <ul>
 * <li>each floor a cave: its floor blocks (giving that floor's light), rock under them, air over them as tall as its roof
 * goes there (AbyssLayout.ceiling), its roof of rock over that, walls of rock all round (OMORI's dark purple spikes);</li>
 * <li>its ladders: down, a hole in the upper floor with the ladder in it; up, the ladder standing on the lower floor up
 * into a hole in its roof (a short shaft, black inside);</li>
 * <li>its rays of light: a hole in the roof (the light itself is drawn: client/AbyssClient);</li>
 * <li>LOWER 4's whirlpools, every WATERMELON (blue: a CHARM's; green: a thing's);</li>
 * <li>ABBI'S LAIR: a hall of static, walls and roof, its floor black.</li>
 * </ul>
 */
public final class AbyssBuilder {

    /** The way it is built now. */
    public static final int VERSION = 3;
    /** How far up the walls of a cave go over its floor (over its highest roof). */
    private static final int WALL_UP = AbyssLayout.HIGH + 2;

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
                    for (int y = AbyssLayout.Floor.FINAL.y - 4; y < AbyssLayout.Floor.ENTRANCE.y + WALL_UP + AbyssLayout.SHAFT + 6; y++) {
                        if (!level.getBlockState(p.set(x, y, z)).isAir()) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                        }
                    }
                }
            }
        }
        BlockState rock = AbyssBlocks.ROCK.get().defaultBlockState(), black = AbyssBlocks.BLACK.get().defaultBlockState();
        for (AbyssLayout.Floor floor : AbyssLayout.Floor.values()) {
            if (floor == AbyssLayout.Floor.FINAL) {
                continue;
            }
            int y = floor.y;
            BlockState top = AbyssBlocks.FLOOR.get().defaultBlockState().setValue(AbyssBlocks.LIGHT, floor.light);
            for (int x = AbyssLayout.MIN_X - 1; x <= AbyssLayout.MAX_X + 1; x++) {
                for (int z = AbyssLayout.MIN_Z - 1; z <= AbyssLayout.MAX_Z + 1; z++) {
                    if (AbyssLayout.floorAt(floor, x, z)) {
                        int h = AbyssLayout.ceiling(floor, x, z);
                        level.setBlock(p.set(x, y, z), top, 2 | 16);
                        for (int d = 1; d < AbyssLayout.THICK; d++) {
                            level.setBlock(p.set(x, y - d, z), rock, 2 | 16);
                        }
                        for (int d = h + 1; d <= WALL_UP; d++) {
                            level.setBlock(p.set(x, y + d, z), rock, 2 | 16);
                        }
                    } else if (AbyssLayout.wallAt(floor, x, z)) {
                        for (int d = -(AbyssLayout.THICK - 1); d <= WALL_UP; d++) {
                            level.setBlock(p.set(x, y + d, z), rock, 2 | 16);
                        }
                    }
                }
            }
        }
        // ABBI'S LAIR: its floor black, its walls and roof static.
        int fy = AbyssLayout.Floor.FINAL.y;
        BlockState noise = AbyssBlocks.STATIC.get().defaultBlockState();
        for (int x = AbyssLayout.LAIR_X0 - 1; x <= AbyssLayout.LAIR_X1 + 1; x++) {
            for (int z = AbyssLayout.LAIR_Z0 - 1; z <= AbyssLayout.LAIR_Z1 + 1; z++) {
                boolean edge = x < AbyssLayout.LAIR_X0 || x > AbyssLayout.LAIR_X1 || z < AbyssLayout.LAIR_Z0 || z > AbyssLayout.LAIR_Z1;
                level.setBlock(p.set(x, fy, z), edge ? noise : black, 2 | 16);
                level.setBlock(p.set(x, fy - 1, z), black, 2 | 16);
                for (int y = 1; y <= AbyssLayout.LAIR_TALL + 1; y++) {
                    if (edge || y == AbyssLayout.LAIR_TALL + 1) {
                        level.setBlock(p.set(x, fy + y, z), noise, 2 | 16);
                    }
                }
            }
        }
        // The ladders: down, a hole in the upper floor; up, the ladder up through a hole in the lower one's roof.
        for (AbyssLayout.Ladder l : AbyssLayout.LADDERS) {
            level.setBlock(p.set(l.x(), l.upper().y, l.z()), AbyssBlocks.LADDER_HOLE.get().defaultBlockState()
                    .setValue(AbyssBlocks.LIGHT, l.upper().light), 2 | 16);
            double[] foot = AbyssLayout.beside(l.lower(), l.x(), l.z());
            Direction facing = Direction.fromYRot(foot[2]);
            BlockState ladder = AbyssBlocks.LADDER.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
            int roof = shaft(level, l.lower(), l.x(), l.z(), l.lower() == AbyssLayout.Floor.FINAL ? noise : black, rock);
            for (int y = l.lower().y + 1; y < roof; y++) {
                level.setBlock(p.set(l.x(), y, l.z()), ladder, 2 | 16);
            }
        }
        // The rays of light's holes.
        for (AbyssLayout.Light light : AbyssLayout.LIGHTS) {
            shaft(level, light.floor(), (int) Math.floor(light.x()), (int) Math.floor(light.z()),
                    light.floor() == AbyssLayout.Floor.FINAL ? noise : rock, rock);
        }
        // LOWER 4's whirlpools.
        int wy = AbyssLayout.Floor.LOWER_4.y;
        for (AbyssLayout.Whirlpool w : AbyssLayout.WHIRLPOOLS) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (!AbyssLayout.floorAt(AbyssLayout.Floor.LOWER_4, w.x() + dx, w.z() + dz)) {
                        continue;
                    }
                    level.setBlock(p.set(w.x() + dx, wy, w.z() + dz),
                            AbyssBlocks.WHIRLPOOL.get().defaultBlockState().setValue(AbyssBlocks.Whirlpool.PART, (dz + 1) * 3 + dx + 1), 2 | 16);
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

    /**
     * A hole up through the roof over (x, z) of a floor: SHAFT blocks of air over where its roof was, lined with
     * {@code lining}, shut over the top with {@code lid}. Where its top is (the first block of its lid).
     */
    private static int shaft(ServerLevel level, AbyssLayout.Floor floor, int x, int z, BlockState lining, BlockState lid) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int roof = floor.y + AbyssLayout.ceiling(floor, x, z) + 1, top = roof + AbyssLayout.SHAFT;
        for (int y = roof; y < top; y++) {
            level.setBlock(p.set(x, y, z), Blocks.AIR.defaultBlockState(), 2 | 16);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                level.setBlock(p.set(x + d.getStepX(), y, z + d.getStepZ()), lining, 2 | 16);
            }
            for (int[] c : new int[][]{{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
                level.setBlock(p.set(x + c[0], y, z + c[1]), lining, 2 | 16);
            }
        }
        level.setBlock(p.set(x, top, z), lid, 2 | 16);
        return top;
    }
}
