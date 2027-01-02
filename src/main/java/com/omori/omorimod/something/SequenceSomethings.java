package com.omori.omorimod.something;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SOMETHINGS about BLACK SPACE's first, third, fourth, fifth and fourteenth sequences (the user, 2026-12-24: "haz que haya
 * variantes debiles de something como, angi salli merci, con estadisticas pensadas para enfrentar a un omori nivel 40
 * spawneando naturalmente en los segmentos 1,3,4,5,14"): weaker than those of THE ABYSS, for one OMORI of level 40 alone.
 * As a world's monsters they come by themselves, out of sight of whoever is there or far enough, a few about each OMORI,
 * and are gone once nobody is near; beaten, others come. None is saved. Some are about already as OMORI comes in (the user,
 * the same day: "ya habra algunos spawneados al entrar por primera vez"); beaten, they give nothing of any kind ("ni clams ni
 * experiencia de ningun tipo").
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SequenceSomethings {

    /** The sequences' maps, and how many of them there are about one OMORI there. */
    public static final Map<Integer, Integer> MAPS = Map.of(448, 5, 265, 6, 505, 6, 454, 6, 463, 3);
    public static final int LEVEL = 40;
    /** Against their kind's: HEART (two or three hits: here four to six), the most of its HEART a hit takes from anyone. */
    public static final float HEART_TIMES = 2, SHARE_MOST = 0.08F;
    private static final SomethingKind[] KINDS = {SomethingKind.ANGI, SomethingKind.SALLI, SomethingKind.MERCI, SomethingKind.CINDI,
            SomethingKind.DOROTHI, SomethingKind.LILLI, SomethingKind.NANCI};
    private static final String TAG = OmoriMod.MOD_ID + ":sequence_something";
    /** How far from OMORI they come (blocks): in its sight; behind it; at most; how far they are gone from; apart from one another. */
    private static final double SEEN = 22, UNSEEN = 14, FURTHEST = 40, GONE = 64, APART = 8;
    /** Between one and the next (ticks), about each OMORI. */
    private static final int OFTEN = 100;
    /** As OMORI comes in: how many short of the most are there already, tried for up to so long (ticks). */
    private static final int SHORT = 1, SETTLES = 40;

    private static final Map<java.util.UUID, Integer> NEXT = new HashMap<>();
    /** The map each OMORI is in, and since when (the server's ticks). */
    private static final Map<java.util.UUID, In> IN = new HashMap<>();

    private record In(int map, int since) {
    }

    /** For tests: none comes by itself. */
    public static boolean holdForTests;

    private SequenceSomethings() {
    }

    public static boolean is(Entity entity) {
        return entity.getPersistentData().contains(TAG);
    }

    public static List<SomethingMob> about(ServerLevel level, Vec3 at) {
        return level.getEntitiesOfClass(SomethingMob.class, new AABB(at, at).inflate(GONE), m -> is(m) && m.isAlive());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        int now = event.getServer().getTickCount();
        if (now % 10 != 3 || holdForTests) {
            return;
        }
        ServerLevel level = event.getServer().getLevel(com.omori.omorimod.blackspace.BlackSpace.SEQUENCES);
        if (level == null || level.players().isEmpty()) {
            return;
        }
        for (ServerPlayer player : List.copyOf(level.players())) {
            int map = Headspace.mapAt(player.getX(), player.getY(), player.getZ());
            Integer most = MAPS.get(map);
            if (most == null || !player.isAlive() || player.isSpectator() || OmoriDefeat.active(player) || level.getDifficulty() == Difficulty.PEACEFUL) {
                NEXT.remove(player.getUUID());
                IN.remove(player.getUUID());
                continue;
            }
            // (Coming in: most of them about already, wherever it does not look. Then another now and then.)
            In in = IN.get(player.getUUID());
            if (in == null || in.map != map) {
                IN.put(player.getUUID(), in = new In(map, now));
                NEXT.put(player.getUUID(), now + SETTLES + OFTEN);
            }
            if (now - in.since <= SETTLES) {
                List<SomethingMob> already = new java.util.ArrayList<>(about(level, player.position()));
                while (already.size() < most - SHORT) {
                    Vec3 at = place(level, player, map, already);
                    SomethingMob one = at == null ? null : comeAny(level, at);
                    if (one == null) {
                        break;
                    }
                    already.add(one);
                }
                continue;
            }
            if (now < NEXT.getOrDefault(player.getUUID(), 0)) {
                continue;
            }
            NEXT.put(player.getUUID(), now + OFTEN + level.random.nextInt(OFTEN));
            List<SomethingMob> about = about(level, player.position());
            // (Any of them made to come out more often, or never: so many more now and then, or fewer.)
            for (int n = Math.min(most - about.size(), FoeRules.coming(KINDS, level.random)); n > 0; n--) {
                Vec3 at = place(level, player, map, about);
                SomethingMob one = at == null ? null : comeAny(level, at);
                if (one != null) {
                    about.add(one);
                }
            }
        }
        if (now % 40 == 3) {
            // (Nobody near any more: gone.)
            for (Entity entity : java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(), false).filter(e -> e != null && is(e)).toList()) {
                if (level.players().stream().noneMatch(p -> p.distanceToSqr(entity) < GONE * GONE)) {
                    entity.discard();
                }
            }
        }
    }

    /** Somewhere there for one: open ground, room for it, far enough or out of OMORI's sight, away from the others. */
    @Nullable
    private static Vec3 place(ServerLevel level, ServerPlayer player, int id, List<SomethingMob> about) {
        HsMap map = Headspace.map(id);
        HsWorld.Placement place = HsWorld.placement(id);
        RandomSource random = level.random;
        Vec3 eyes = player.getViewVector(1).multiply(1, 0, 1).normalize();
        for (int i = 0; i < 24; i++) {
            double turn = random.nextDouble() * Math.PI * 2, far = UNSEEN + random.nextDouble() * (FURTHEST - UNSEEN);
            int tx = Math.floorDiv((int) Math.floor(player.getX() + Math.cos(turn) * far) - place.blockX(0), 2);
            int ty = Math.floorDiv((int) Math.floor(player.getZ() + Math.sin(turn) * far) - place.blockZ(0), 2);
            if (tx < 1 || ty < 1 || tx >= map.width - 1 || ty >= map.height - 1 || map.solid(tx, ty) || map.cell(tx, ty) != '.') {
                continue;
            }
            Vec3 at = new Vec3(place.blockX(tx) + 1, place.y() + 1 + 2 * map.level(tx, ty), place.blockZ(ty) + 1);
            Vec3 to = at.subtract(player.position()).multiply(1, 0, 1);
            boolean seen = to.normalize().dot(eyes) > 0.35;
            BlockPos under = BlockPos.containing(at).below();
            if (to.length() < (seen ? SEEN : UNSEEN) || !level.isLoaded(under) || !level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)
                    || !level.noCollision(new AABB(at.x - 0.8, at.y + 0.05, at.z - 0.8, at.x + 0.8, at.y + 2.7, at.z + 0.8))
                    || about.stream().anyMatch(m -> m.position().distanceTo(at) < APART)) {
                continue;
            }
            return at;
        }
        return null;
    }

    /** One of them there, whichever, each as often as it is set to come out (null: none of them ever does, or it is not there). */
    @Nullable
    private static SomethingMob comeAny(ServerLevel level, Vec3 at) {
        SomethingKind kind = FoeRules.which(KINDS, level.random);
        return kind == null ? null : come(level, kind, at);
    }

    /** One of them there. */
    @Nullable
    public static SomethingMob come(ServerLevel level, SomethingKind kind, Vec3 at) {
        SomethingMob something = SomethingEntities.type(kind).create(level);
        if (something == null) {
            return null;
        }
        something.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
        something.setHeartTimes(HEART_TIMES);
        something.setShareMost(SHARE_MOST);
        something.setOmoriLevel(FoeRules.of(kind).level(FoePlace.BLACK_SPACE, level.random));
        something.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.NATURAL, null);
        something.setHealth(something.getMaxHealth());
        something.markSummoned();
        something.setPersistenceRequired();
        something.getPersistentData().putBoolean(TAG, true);
        level.addFreshEntity(something);
        return something;
    }

    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        NEXT.clear();
        IN.clear();
    }

    /** Not of the world's: one of them saved with its chunk doesn't come back with it. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && !event.getLevel().isClientSide() && is(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
