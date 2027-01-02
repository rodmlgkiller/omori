package com.omori.omorimod.rift;

import com.omori.omorimod.deepwell.DeepWellBlocks;
import com.omori.omorimod.deepwell.DeepWellSpawner;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.glitch.GlitchEntities;
import com.omori.omorimod.glitch.GlitchKind;
import com.omori.omorimod.glitch.GlitchMob;
import com.omori.omorimod.glitch.GlitchSpawner;
import com.omori.omorimod.glitch.GlitchSwimmer;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.melon.WatermelonBlocks;
import com.omori.omorimod.melon.WatermelonLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The GLITCH RIFTS of the DEEP WELL's sea (the user's, 2026-12-17: "estas rifts se generaran como trozos de mar son rifts
 * que se hunden en el terreno"): they come once the beach it is reached from is restored (ForestSegments.Segment.BEACH).
 * Not a piece of a map laid on the ground, as the others (GlitchRifts): a piece of sea sunk into it, its top level with the
 * ground, its floor (SeaFloor) the DEEP WELL's sand and rock, full of water of its own (SeaWater), the DEEP WELL's glitches
 * in it and its corals on its floor (client/SeaRiftClient). Its walls made good (nothing of it runs out into a cave or
 * down a slope); what was there put back as it goes, as with any rift, and whatever ran out of it dried.
 */
public final class SeaRift {

    /** What a rift of the sea has for its map: the beach's (OMORI's 90). */
    public static final int MAP = 90;
    /** How far the ground may go over its water and under it (blocks). */
    private static final int OVER = 5, UNDER = 2;
    /** How much is cleared over its water (trees). */
    private static final int CLEAR = 12;
    /** The most blocks of its water gone elsewhere dried as it goes. */
    private static final int MOST_SPILT = 20000;

    private SeaRift() {
    }

    /** Whether that segment's rifts are pieces of sea. */
    public static boolean of(ForestSegments.Segment segment) {
        return segment == ForestSegments.Segment.BEACH;
    }

    /** A new shape: as the others' (GlitchRifts.shape), a bit bigger, of no map. */
    @Nullable
    static GlitchRifts.Shape shape(RandomSource random) {
        for (int attempt = 0; attempt < 20; attempt++) {
            int rx = 5 + random.nextInt(3), ry = 5 + random.nextInt(3), w = 2 * rx + 1, h = 2 * ry + 1;
            boolean[] mask = GlitchRifts.blob(rx, ry, random, (i, j) -> true);
            int size = 0;
            for (boolean b : mask) if (b) size++;
            if (size >= 48) {
                return new GlitchRifts.Shape(0, 0, w, h, mask);
            }
        }
        return null;
    }

    /**
     * Its water's top block's y (the ground's at its lower quarter) and the highest ground over it, with its corner at
     * originX, originZ; null if the ground isn't fit: not all there yet, water or lava on it or round it, too steep,
     * anything with something kept in it (chests, furnaces, spawners...) down to its floor.
     */
    @Nullable
    static int[] site(ServerLevel level, GlitchRifts.Shape shape, int originX, int originZ, long seed) {
        List<Integer> heights = new ArrayList<>();
        SeaFloor whole = new SeaFloor(shape.mask(), shape.w(), shape.h(), seed, SeaFloor.MOST);
        for (int j = -1; j <= whole.h; j++) {
            for (int i = -1; i <= whole.w; i++) {
                if (whole.deepestBy(i, j) == 0) continue;
                int x = originX + i, z = originZ + j;
                if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
                    return null;
                }
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (!level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) {
                    return null;
                }
                heights.add(y);
            }
        }
        if (heights.isEmpty()) {
            return null;
        }
        heights.sort(Integer::compare);
        int ground = heights.get(heights.size() / 4), top = ground - 1, highest = heights.get(heights.size() - 1);
        if (highest - ground > OVER || ground - heights.get(0) > UNDER || top - SeaFloor.LEAST < level.getMinBuildHeight()
                || highest + CLEAR >= level.getMaxBuildHeight()) {
            return null;
        }
        SeaFloor floor = new SeaFloor(shape.mask(), shape.w(), shape.h(), seed, top - level.getMinBuildHeight());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int j = -1; j <= floor.h; j++) {
            for (int i = -1; i <= floor.w; i++) {
                int deep = floor.deepestBy(i, j);
                if (deep == 0) continue;
                for (int y = Math.max(level.getMinBuildHeight(), top - deep - 1); y <= highest + CLEAR; y++) {
                    pos.set(originX + i, y, originZ + j);
                    if (level.getBlockEntity(pos) != null || y >= top && !level.getFluidState(pos).isEmpty()) {
                        return null;
                    }
                }
            }
        }
        return new int[]{top, highest};
    }

    /** Dug: its walls and its floor first, then its water, then what is over it cleared; whoever stood there falls in. */
    static void tear(ServerLevel level, GlitchRift rift) {
        SeaFloor floor = rift.seaFloor(level);
        BlockState sand = DeepWellBlocks.SAND.get().defaultBlockState(), rock = DeepWellBlocks.ROCK.get().defaultBlockState();
        BlockState water = SeaWater.BLOCK.get().defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        int top = rift.floorY, least = level.getMinBuildHeight();
        for (int j = -1; j <= floor.h; j++) {
            for (int i = -1; i <= floor.w; i++) {
                int deepest = floor.deepestBy(i, j), deep = floor.depth(i, j);
                if (deepest == 0) continue;
                int x = rift.originX + i, z = rift.originZ + j;
                if (deep > 0) {
                    // Its floor, and under it as far down as the water beside it goes.
                    for (int y = Math.max(least, top - deepest - 1); y < top - deep; y++) {
                        GlitchRifts.put(level, rift, new BlockPos(x, y, z), rock);
                    }
                    GlitchRifts.put(level, rift, new BlockPos(x, top - deep, z), floor.rock(i, j) ? rock : sand);
                } else {
                    // Its wall: rock under the ground; the ground itself its edge, sand where there is none so high.
                    int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    for (int y = Math.max(least, top - deepest); y <= top; y++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        if (y == top && level.getBlockState(pos).isCollisionShapeFullBlock(level, pos)) continue;
                        GlitchRifts.put(level, rift, pos, y >= ground || y == top ? sand : rock);
                    }
                }
            }
        }
        for (int j = 0; j < floor.h; j++) {
            for (int i = 0; i < floor.w; i++) {
                int deep = floor.depth(i, j);
                if (deep == 0) continue;
                int x = rift.originX + i, z = rift.originZ + j;
                for (int y = Math.max(top, rift.top) + CLEAR; y > top; y--) {
                    GlitchRifts.put(level, rift, new BlockPos(x, y, z), air);
                }
                for (int y = top - deep + 1; y <= top; y++) {
                    GlitchRifts.put(level, rift, new BlockPos(x, y, z), water);
                }
            }
        }
    }

    /** Now and then a WATERMELON lying on its floor, where it is deep (as in the DEEP WELL). */
    static void melon(ServerLevel level, GlitchRift rift) {
        RandomSource random = level.getRandom();
        int[] at = column(rift, rift.seaFloor(level), random, 3, false);
        if (at != null) {
            WatermelonLoot.Stage stage = WatermelonLoot.Stage.forLevel(GlitchSpawner.mostLevelOfRift(rift.map));
            GlitchRifts.put(level, rift, new BlockPos(rift.originX + at[0], rift.floorY - at[2] + 1, rift.originZ + at[1]),
                    WatermelonBlocks.WATERMELONS.get(stage.ordinal()).get().defaultBlockState());
        }
    }

    /** One of its columns at least that deep (or as deep as its deepest goes): i, j, its depth; null if none. */
    @Nullable
    private static int[] column(GlitchRift rift, SeaFloor floor, RandomSource random, int least, boolean rocks) {
        List<int[]> all = new ArrayList<>();
        for (int j = 0; j < floor.h; j++) {
            for (int i = 0; i < floor.w; i++) {
                int deep = floor.depth(i, j);
                if (deep >= least && (rocks || !floor.rock(i, j))) all.add(new int[]{i, j, deep});
            }
        }
        return all.isEmpty() ? least > 2 ? column(rift, floor, random, least - 1, rocks) : null : all.get(random.nextInt(all.size()));
    }

    /** Its water that ran out of it (someone dug its edge away): dried. Before it is put back. */
    static void dry(ServerLevel level, GlitchRift rift) {
        Deque<BlockPos> todo = new ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        for (long at : rift.saved.keySet()) {
            BlockPos pos = BlockPos.of(at);
            if (SeaWater.is(level.getFluidState(pos)) && seen.add(at)) todo.add(pos);
        }
        int spilt = 0;
        while (!todo.isEmpty() && spilt < MOST_SPILT) {
            BlockPos pos = todo.poll();
            if (!rift.saved.containsKey(pos.asLong())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                spilt++;
            }
            for (Direction d : Direction.values()) {
                BlockPos next = pos.relative(d);
                if (!seen.contains(next.asLong()) && level.hasChunkAt(next) && SeaWater.is(level.getFluidState(next))) {
                    seen.add(next.asLong());
                    todo.add(next);
                }
            }
        }
    }

    /** Whoever was in it as it went (its glitches aside, gone with it): up onto the ground put back. */
    static void lift(ServerLevel level, GlitchRift rift) {
        AABB in = new AABB(rift.originX, rift.floorY - SeaFloor.MOST - 1, rift.originZ, rift.originX + 2 * rift.w, rift.floorY + 2,
                rift.originZ + 2 * rift.h);
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, in, e -> !(e instanceof GlitchMob) && !e.isSpectator())) {
            if (!rift.covers(one.getBlockX(), one.getBlockZ()) || level.noCollision(one)) continue;
            one.teleportTo(one.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, one.getBlockX(), one.getBlockZ()), one.getZ());
        }
    }

    // ---------------------------------------------------------------- its glitches

    /** One of the DEEP WELL's glitches in it: a fish in its water, anyone else on its floor; null if none fit there just now. */
    @Nullable
    static GlitchMob spawn(ServerLevel level, GlitchRift rift, RandomSource random) {
        SeaFloor floor = rift.seaFloor(level);
        for (int attempt = 0; attempt < 8; attempt++) {
            int[] at = column(rift, floor, random, 5, true);
            if (at == null) {
                return null;
            }
            double x = rift.originX + at[0] + 0.5, z = rift.originZ + at[1] + 0.5;
            GlitchKind kind = DeepWellSpawner.pick(level, x, z, random);
            GlitchMob glitch = kind == null ? null : GlitchEntities.type(kind).create(level);
            if (glitch == null) {
                continue;
            }
            double foot = rift.floorY - at[2] + 1, room = at[2] - 0.2 - glitch.getBbHeight();
            glitch.moveTo(x, glitch instanceof GlitchSwimmer ? foot + Math.max(0, room) * random.nextDouble() : foot, z, random.nextFloat() * 360, 0);
            if (room < 0 || !level.noCollision(glitch)) {
                continue;
            }
            glitch.setOmoriLevel(FoeRules.of(kind).level(FoePlace.SEA_RIFTS, random));
            // (The DEEP WELL's floor is walked as light as air: here, in real water, no slower.)
            var slowed = glitch.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY);
            if (slowed != null) {
                slowed.setBaseValue(1);
            }
            glitch.finalizeSpawn(level, level.getCurrentDifficultyAt(glitch.blockPosition()), MobSpawnType.NATURAL, null);
            glitch.getPersistentData().putInt(GlitchRifts.TAG, rift.id);
            level.addFreshEntity(glitch);
            return glitch;
        }
        return null;
    }

    /** The piece of sea a glitch came with, if it did and it is still there (the server's); null otherwise. */
    @Nullable
    public static GlitchRift of(GlitchMob glitch) {
        if (!(glitch.level() instanceof ServerLevel level) || !glitch.getPersistentData().contains(GlitchRifts.TAG)) {
            return null;
        }
        GlitchRift rift = GlitchRifts.byId(level.getServer(), glitch.getPersistentData().getInt(GlitchRifts.TAG));
        return rift != null && rift.isSea() && rift.phase == GlitchRift.Phase.OPEN ? rift : null;
    }

    /** The nearest to {@code to} a fish so tall gets without leaving its water, on the way there from its middle. */
    public static Vec3 within(ServerLevel level, GlitchRift rift, Vec3 to, double tall) {
        SeaFloor floor = rift.seaFloor(level);
        double x = to.x, z = to.z;
        for (int k = 1; k <= 16 && floor.in(Mth.floor(x) - rift.originX, Mth.floor(z) - rift.originZ) < 1.5; k++) {
            x = Mth.lerp(k / 16.0, to.x, rift.centreX());
            z = Mth.lerp(k / 16.0, to.z, rift.centreZ());
        }
        int deep = floor.depth(Mth.floor(x) - rift.originX, Mth.floor(z) - rift.originZ);
        double foot = rift.floorY - deep + 1.05, head = highest(rift, tall);
        return new Vec3(x, Math.max(foot, Math.min(head, to.y)), z);
    }

    /** How high the feet of a fish so tall may be in it: its back just under its water's top. */
    public static double highest(GlitchRift rift, double tall) {
        return rift.floorY + 0.85 - tall;
    }

    /** Somewhere in its water, for a fish with nothing to do. */
    public static Vec3 somewhere(ServerLevel level, GlitchRift rift, RandomSource random, double tall) {
        int[] at = column(rift, rift.seaFloor(level), random, 4, true);
        return at == null ? rift.centre().getCenter() : within(level, rift, new Vec3(rift.originX + at[0] + 0.5,
                rift.floorY - at[2] + 1 + random.nextDouble() * at[2], rift.originZ + at[1] + 0.5), tall);
    }
}
