package com.omori.omorimod.spider;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.foe.book.BlackSpaceSheets;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToIntFunction;

/**
 * SPIDER (map 459, BLACK SPACE's ninth sequence) full of small spiders (the user, 2026-12-24: "apareceran una gran cantidad de
 * something arañas pequeñas escarbando y saliendo del suelo constantemente"): from a few seconds after OMORI comes in, always
 * more of them out of the ground about it, its key had or not, till it goes; those it leaves far behind go back. How often and
 * how many: as the settings say (omori-foes.toml: foe/book/BlackSpaceSheets); those in the overworld, by the fears' own.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SpiderNest {

    public static final int MAP = 459;
    /** In ticks: from coming in till the first; between one and the next, and up to so many more. How many at once about one OMORI. */
    public static final int WAITS = 80, OFTEN = 9, OFTEN_MORE = 9;
    public static final int MOST = 16;
    /** How far from OMORI they come out, and how far behind they are left (blocks); apart from one another. */
    private static final double NEAREST = 4, FURTHEST = 13, LEFT = 30, APART = 1.2;

    private static final List<SmallSpider> ones = new ArrayList<>();
    private static final Map<UUID, Integer> NEXT = new HashMap<>();
    /** Those on each OMORI, the first that climbed first; how many at most (the user, later that day: "las arañas [...] se deben poder stackear"). */
    private static final Map<UUID, List<SmallSpider>> RIDDEN = new HashMap<>();
    public static final int MOST_ON = 6;
    /** What of SPEED DOWN those on it have given each (its amplifier), so long at a time (ticks), told anew every so often. */
    private static final Map<UUID, Integer> SLOWED = new HashMap<>();
    private static final int SLOWS = 50, SLOWS_AGAIN = 20;

    /** For tests: none comes by itself. */
    public static boolean holdForTests;

    private SpiderNest() {
    }

    /** What is set of them. */
    private static FoeRules rules() {
        return FoeRules.of(SmallSpiderKind.ONE);
    }

    static boolean there(ServerPlayer player) {
        // (Or in the overworld, afraid of them: fear/WorldFears.)
        return player.isAlive() && !player.isRemoved() && !player.isSpectator() && !OmoriDefeat.active(player)
                && (player.level().dimension() == Headspace.levelOf(MAP) && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == MAP
                || com.omori.omorimod.fear.WorldFears.spidersAfter(player));
    }

    @Nullable
    static ServerPlayer nearest(SmallSpider one) {
        return ((ServerLevel) one.level()).players().stream().filter(p -> there(p) && !p.isCreative() && one.after(p)).min(Comparator.comparingDouble(one::distanceToSqr)).orElse(null);
    }

    public static List<SmallSpider> ones() {
        return ones.stream().filter(o -> !o.isRemoved()).toList();
    }

    // ---------------------------------------------------------------- on OMORI

    /** Whether there is room on it for one more. */
    static boolean free(ServerPlayer player) {
        return allOn(player).size() < rules().many(BlackSpaceSheets.SPIDER_CLIMB, MOST_ON) && player.connection != null;
    }

    static void on(ServerPlayer player, SmallSpider spider) {
        RIDDEN.computeIfAbsent(player.getUUID(), u -> new ArrayList<>()).add(spider);
        slow(player);
    }

    static void off(ServerPlayer player, SmallSpider spider) {
        List<SmallSpider> on = RIDDEN.get(player.getUUID());
        if (on != null && on.remove(spider)) {
            if (on.isEmpty()) {
                RIDDEN.remove(player.getUUID());
            }
            slow(player);
        }
    }

    public static List<SmallSpider> allOn(Player player) {
        return RIDDEN.getOrDefault(player.getUUID(), List.of());
    }

    /** Which of its places over that player's eyes and on its head that one has. */
    static int place(Player player, SmallSpider spider) {
        return Math.max(0, allOn(player).indexOf(spider));
    }

    /** The last to climb onto that player, or null. */
    @Nullable
    public static SmallSpider on(Player player) {
        List<SmallSpider> on = allOn(player);
        return on.isEmpty() ? null : on.get(on.size() - 1);
    }

    /** SPEED DOWN, one amplifier for each on it: one less as each falls, none once the last has. */
    private static void slow(ServerPlayer player) {
        int now = allOn(player).size() - 1;
        Integer was = now < 0 ? SLOWED.remove(player.getUUID()) : SLOWED.put(player.getUUID(), now);
        MobEffectInstance has = player.getEffect(ModEffects.SPEED_DOWN);
        if (was != null && was > now && has != null && has.getAmplifier() == was && has.getDuration() <= SLOWS) {
            player.removeEffect(ModEffects.SPEED_DOWN);
        }
        if (now >= 0) {
            player.addEffect(new MobEffectInstance(ModEffects.SPEED_DOWN, SLOWS, now));
        }
    }

    /** Those on it still: its SPEED DOWN told anew (fear/WorldFears). */
    public static void keepSlow(ServerPlayer player) {
        slow(player);
    }

    /** A click of that player's on that one of those over its eyes. */
    public static void clicked(ServerPlayer player, int spider) {
        for (SmallSpider one : List.copyOf(allOn(player))) {
            if (one.getId() == spider) {
                one.click(player);
            }
        }
    }

    // ---------------------------------------------------------------- every tick

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().getLevel(Headspace.levelOf(MAP));
        if (level == null || level.players().isEmpty() && ones.isEmpty()) {
            return;
        }
        int now = event.getServer().getTickCount();
        ones.removeIf(Entity::isRemoved);
        List<ServerPlayer> there = level.players().stream().filter(SpiderNest::there).toList();
        NEXT.keySet().removeIf(id -> there.stream().noneMatch(p -> p.getUUID().equals(id)));
        for (SmallSpider one : List.copyOf(ones)) {
            if (one.state() != SmallSpider.State.ON && there.stream().noneMatch(p -> p.distanceToSqr(one) < LEFT * LEFT)) {
                one.discard();
            }
        }
        if (now % SLOWS_AGAIN == 0) {
            there.stream().filter(p -> !allOn(p).isEmpty()).forEach(SpiderNest::slow);
        }
        FoeSkill nest = BlackSpaceSheets.SPIDER_NEST;
        if (holdForTests || level.getDifficulty() == Difficulty.PEACEFUL || !rules().may(nest)) {
            return;
        }
        for (ServerPlayer player : there) {
            if (now < NEXT.computeIfAbsent(player.getUUID(), u -> now + rules().wait(nest, WAITS))) {
                continue;
            }
            NEXT.put(player.getUUID(), now + rules().wait(nest, OFTEN + level.random.nextInt(OFTEN_MORE)));
            if (ones.stream().filter(o -> o.isAlive() && o.distanceToSqr(player) < LEFT * LEFT).count() < rules().many(nest, MOST)) {
                Vec3 at = place(level, player);
                if (at != null) {
                    come(level, at);
                }
            }
        }
    }

    /** Ground near OMORI for another to come out of. */
    @Nullable
    private static Vec3 place(ServerLevel level, ServerPlayer player) {
        HsMap map = Headspace.map(MAP);
        HsWorld.Placement place = HsWorld.placement(MAP);
        for (int i = 0; i < 20; i++) {
            double turn = level.random.nextDouble() * Math.PI * 2, far = NEAREST + level.random.nextDouble() * (FURTHEST - NEAREST);
            Vec3 at = new Vec3(player.getX() + Math.cos(turn) * far, place.y() + 1, player.getZ() + Math.sin(turn) * far);
            int tx = Math.floorDiv((int) Math.floor(at.x) - place.blockX(0), 2), ty = Math.floorDiv((int) Math.floor(at.z) - place.blockZ(0), 2);
            BlockPos under = BlockPos.containing(at).below();
            if (tx < 0 || ty < 0 || tx >= map.width || ty >= map.height || map.solid(tx, ty) || map.cell(tx, ty) != '.'
                    || !level.isLoaded(under) || !level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)
                    || !level.noCollision(new AABB(at.x - 0.4, at.y + 0.05, at.z - 0.4, at.x + 0.4, at.y + 0.6, at.z + 0.4))
                    || ones.stream().anyMatch(o -> o.position().distanceTo(at) < APART)) {
                continue;
            }
            return at;
        }
        return null;
    }

    /** One of them out of the ground there. */
    @Nullable
    public static SmallSpider come(ServerLevel level, Vec3 at) {
        SmallSpider one = out(level, at, o -> o.rules().level(FoePlace.SPIDERS, o.getRandom()));
        if (one != null) {
            ones.add(one);
        }
        return one;
    }

    /** One of them out of the ground there, for an OMORI of that level, not one of the nest's (the overworld's: fear/WorldFears). */
    @Nullable
    public static SmallSpider oneMore(ServerLevel level, Vec3 at, int omoriLevel) {
        return out(level, at, o -> o.rules().level(FoePlace.OVERWORLD, omoriLevel));
    }

    @Nullable
    private static SmallSpider out(ServerLevel level, Vec3 at, ToIntFunction<SmallSpider> omoriLevel) {
        SmallSpider one = SpiderEntities.SMALL.get().create(level);
        if (one == null) {
            return null;
        }
        one.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
        one.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null);
        one.setOmoriLevel(omoriLevel.applyAsInt(one));
        one.setHealth(one.getMaxHealth());
        one.digs();
        level.addFreshEntity(one);
        return one;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ones.clear();
        NEXT.clear();
        RIDDEN.clear();
        SLOWED.clear();
    }
}
