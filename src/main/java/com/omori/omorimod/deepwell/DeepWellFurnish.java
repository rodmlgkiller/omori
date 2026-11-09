package com.omori.omorimod.deepwell;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.melon.WatermelonBlocks;
import com.omori.omorimod.melon.WatermelonLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * What the DEEP WELL has besides its ground (DeepWellGenerator), set down in each of its chunks the first time it is
 * loaded (made then, or made before any of it was there: its chunk's ModAttachments.DEEP_WELL_FURNISHED says how far it
 * has been furnished): the walls along its paintings (DeepWellSites: invisible, so nobody goes through them) and its
 * WATERMELONS (of OMORI's third stage, as the DEEP WELL's foes are: CHARMS in the blue ones, food in the green ones). And
 * the DEEPER WELL's residents at their homes (DeeperWellResident), whenever a home is loaded with its things (one set down
 * before a chunk's things are loaded would be lost): there, or there again.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class DeepWellFurnish {

    /** How far a chunk is furnished now (a later one done again: its walls, its holes; never its melons again). */
    public static final int FURNISHED = 2;
    /** At most this many chunks furnished a tick. */
    private static final int EACH_TICK = 6;

    private static final Set<Long> QUEUE = new LinkedHashSet<>();

    private DeepWellFurnish() {
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && DeepWell.isIn(level) && event.getChunk() instanceof LevelChunk chunk
                && chunk.getData(ModAttachments.DEEP_WELL_FURNISHED) < FURNISHED) {
            synchronized (QUEUE) {
                QUEUE.add(chunk.getPos().toLong());
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !DeepWell.isIn(level)) {
            return;
        }
        // (Taken out of the queue first: furnishing may load chunks, which come into the queue meanwhile.)
        java.util.List<Long> now = new java.util.ArrayList<>(EACH_TICK);
        synchronized (QUEUE) {
            Iterator<Long> it = QUEUE.iterator();
            while (it.hasNext() && now.size() < EACH_TICK) {
                now.add(it.next());
                it.remove();
            }
        }
        for (long key : now) {
            int cx = ChunkPos.getX(key), cz = ChunkPos.getZ(key);
            // (One no longer loaded: done when it is loaded again.)
            if (level.hasChunk(cx, cz)) {
                furnish(level, level.getChunk(cx, cz));
            }
        }
        // Each resident at home, wherever its home is loaded (its things too: one set down before they are would be lost).
        if (level.getGameTime() % RESIDENTS_EVERY == 0) {
            for (DeepWellSites.Home home : DeepWellSites.homes()) {
                int hx = (int) Math.floor(home.x()), hz = (int) Math.floor(home.z());
                if (level.hasChunk(hx >> 4, hz >> 4) && level.areEntitiesLoaded(ChunkPos.asLong(hx >> 4, hz >> 4))) {
                    atHome(level, home);
                }
            }
        }
    }

    /** How often (ticks) the residents are looked for at their homes. */
    private static final int RESIDENTS_EVERY = 40;

    /** Furnished now (tests: a chunk loaded meanwhile). */
    public static void furnish(ServerLevel level, LevelChunk chunk) {
        int was = chunk.getData(ModAttachments.DEEP_WELL_FURNISHED);
        if (was >= FURNISHED) {
            return;
        }
        ChunkPos at = chunk.getPos();
        int x0 = at.getMinBlockX(), z0 = at.getMinBlockZ();
        BlockState wall = DeepWellBlocks.WALL.get().defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        if (was > 0) {
            // (An earlier way of furnishing it: its walls taken away first.)
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    for (int y = DeepWellTerrain.BOTTOM; y < DeepWellTerrain.SURFACE; y++) {
                        if (chunk.getBlockState(p.set(x0 + dx, y, z0 + dz)).is(DeepWellBlocks.WALL.get())) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
        // Its paintings' walls (those of them in this chunk).
        for (DeepWellSites.Painting painting : DeepWellSites.paintingsNear(x0 + 8, z0 + 8)) {
            double reach = DeepWellSites.width(painting) / 2 + 2;
            if (painting.x() + reach < x0 || painting.x() - reach > x0 + 16 || painting.z() + reach < z0 || painting.z() - reach > z0 + 16) {
                continue;
            }
            for (int[] c : DeepWellSites.wall(painting)) {
                if (c[0] >> 4 == at.x && c[2] >> 4 == at.z && c[1] < DeepWellTerrain.SURFACE && level.getBlockState(p.set(c[0], c[1], c[2])).isAir()) {
                    level.setBlock(p, wall, 2);
                }
            }
        }
        // Its share of the holes the KEYS left (DeepWellSites.hole): their nine blocks, each with its piece of the picture.
        int cell = DeepWellSites.HOLE_CELL;
        for (int ci = Math.floorDiv(x0 - 1, cell); ci <= Math.floorDiv(x0 + 16, cell); ci++) {
            for (int cj = Math.floorDiv(z0 - 1, cell); cj <= Math.floorDiv(z0 + 16, cell); cj++) {
                int[] hole = DeepWellSites.hole(ci, cj);
                if (hole == null) {
                    continue;
                }
                int y = DeepWellTerrain.top(hole[0], hole[1]);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        int bx = hole[0] + dx, bz = hole[1] + dz;
                        if (bx >> 4 != at.x || bz >> 4 != at.z) {
                            continue;
                        }
                        level.setBlock(p.set(bx, y, bz), DeepWellBlocks.HOLE.get().defaultBlockState()
                                .setValue(DeepWellBlocks.KeyHole.PART, (dz + 1) * 3 + dx + 1), 2);
                        // (Nothing left standing on it.)
                        BlockState over = level.getBlockState(p.set(bx, y + 1, bz));
                        if (!over.isAir() && !over.is(DeepWellBlocks.WALL.get()) && over.getFluidState().isEmpty()) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
        if (was == 0) {
            // Its WATERMELON, if it has one.
            int[] melon = DeepWellSites.melon(at.x, at.z);
            if (melon != null) {
                p.set(melon[0], DeepWellTerrain.top(melon[0], melon[1]) + 1, melon[1]);
                if (level.getBlockState(p).isAir()) {
                    int stage = WatermelonLoot.Stage.THREE.ordinal();
                    level.setBlock(p, (melon[2] == 1 ? WatermelonBlocks.CHARM_WATERMELONS : WatermelonBlocks.WATERMELONS).get(stage).get().defaultBlockState(), 2);
                }
            }
        }
        chunk.setData(ModAttachments.DEEP_WELL_FURNISHED, FURNISHED);
        chunk.setUnsaved(true);
    }

    /** A resident at its home: there (once), or there again if it isn't (one too many: gone). */
    static void atHome(ServerLevel level, DeepWellSites.Home home) {
        DeeperWellResident.Who who = DeeperWellResident.Who.values()[home.index()];
        net.minecraft.world.phys.AABB round = new net.minecraft.world.phys.AABB(home.x() - 8, DeepWellTerrain.BOTTOM, home.z() - 8,
                home.x() + 8, DeepWellTerrain.SURFACE, home.z() + 8);
        java.util.List<DeeperWellResident> there = level.getEntitiesOfClass(DeeperWellResident.class, round, r -> r.who() == who);
        for (int i = 1; i < there.size(); i++) {
            there.get(i).discard();
        }
        if (!there.isEmpty()) {
            return;
        }
        DeeperWellResident resident = ModEntities.DEEPER_WELL_RESIDENT.get().create(level);
        if (resident == null) {
            return;
        }
        resident.setWho(who);
        int x = (int) Math.floor(home.x()), z = (int) Math.floor(home.z());
        // (Facing the ship's way, as it is met coming from there.)
        float yaw = (float) Math.toDegrees(Math.atan2(home.x(), -home.z()));
        resident.moveTo(home.x(), DeepWellTerrain.top(x, z) + 1, home.z(), yaw, 0);
        level.addFreshEntity(resident);
    }
}
