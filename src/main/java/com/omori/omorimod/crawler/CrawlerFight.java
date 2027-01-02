package com.omori.omorimod.crawler;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.blackspace.DroppedKeys;
import com.omori.omorimod.foe.FightRewards;
import com.omori.omorimod.foe.book.BlackSpaceSheets;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.network.BlackSpaceEffectPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * INCUBATION CHAMBER's end (map 506, BLACK SPACE's seventeenth sequence; the user, 2026-12-24): its BLACK KEY lies at the far end
 * of it. OMORI near it, KING CRAWLER comes up from under it, eats it, roars, and the fight is on (KingCrawler). Nobody left there
 * for AWAY_TICKS: it is gone, the key where it was. Beaten, it leaves the key for each who fought it, EXP and CLAMS.
 * <p>The bodies lying about there: it eats them; twenty seconds after one is gone a new one comes up out of the ground.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class CrawlerFight {

    public static final int MAP = 506;
    /** Its key's tile; how near it OMORI is as it begins (blocks). */
    public static final int[] KEY = {73, 20};
    public static final double NEAR = 12;
    /** Its rows of ground. */
    private static final double FIRST_ROW = 16.6, LAST_ROW = 24;
    private static final int AWAY_TICKS = 100;
    /** The user's: "resurgiran nuevos del suelo despues de 20 segundos"; coming up for so long (ticks). */
    public static final int BODY_BACK = 20 * 20, BODY_RISES = 34;
    /** How the bodies on the ground are drawn (HsMap.Thing#style), and none higher than that (px). */
    private static final int BODY_STYLE = 21;

    @Nullable
    private static KingCrawler boss;
    private static final Set<UUID> fought = new HashSet<>();
    private static int away;
    /** Each body's: ticks since it was eaten, or -1: there; and how long it is gone (as set as it was eaten). */
    private static int[] eaten = new int[0], back = new int[0];

    private CrawlerFight() {
    }

    private static BlackSpaceSequence sequence() {
        return BlackSpaceSequence.onMap(MAP);
    }

    public static boolean there(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !OmoriDefeat.active(player)
                && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == MAP;
    }

    public static List<ServerPlayer> fighters(ServerLevel level) {
        return level.players().stream().filter(CrawlerFight::there).toList();
    }

    /** ...of those that one of them goes after. */
    @Nullable
    public static ServerPlayer nearest(ServerLevel level, Vec3 to, Predicate<LivingEntity> after) {
        return fighters(level).stream().filter(after).min(Comparator.comparingDouble(p -> p.distanceToSqr(to))).orElse(null);
    }

    @Nullable
    public static KingCrawler boss() {
        return boss == null || boss.isRemoved() ? null : boss;
    }

    public static Vec3 keyAt() {
        return BlackSpace.tileCentre(MAP, KEY);
    }

    /** That place as near to {@code at} as it can be with its middle still on the ground there. */
    public static Vec3 within(Vec3 at, double off) {
        HsWorld.Placement place = HsWorld.placement(MAP);
        HsMap map = Headspace.map(MAP);
        return new Vec3(Mth.clamp(at.x, place.blockX(0) + off, place.blockX(0) + 2 * map.width - off), place.y() + 1,
                Mth.clamp(at.z, place.blockZ(0) + 2 * FIRST_ROW + off, place.blockZ(0) + 2 * LAST_ROW - off));
    }

    // ---------------------------------------------------------------- the bodies

    public static boolean isBody(HsMap.Thing thing) {
        return thing.style() == BODY_STYLE && thing.h() <= 14;
    }

    /** Where each lies. */
    public static List<Vec3> bodies() {
        HsWorld.Placement place = HsWorld.placement(MAP);
        List<Vec3> all = new ArrayList<>();
        for (HsMap.Thing thing : Headspace.map(MAP).things) {
            if (isBody(thing)) {
                all.add(new Vec3(place.blockX(0) + (thing.left() + thing.w() / 2.0) / 16, place.y() + 1, place.blockZ(0) + thing.planeZ() / 16.0));
            }
        }
        return all;
    }

    /** Which is the nearest still there, or -1. */
    static int nearestBody(Vec3 to, double within) {
        List<Vec3> all = bodies();
        int best = -1;
        for (int i = 0; i < all.size(); i++) {
            if (thereStill(i) && all.get(i).distanceTo(to) < within && (best < 0 || all.get(i).distanceTo(to) < all.get(best).distanceTo(to))) {
                best = i;
            }
        }
        return best;
    }

    /** How many lie there now. */
    static int bodiesLeft() {
        return (int) java.util.stream.IntStream.range(0, bodies().size()).filter(CrawlerFight::thereStill).count();
    }

    public static boolean thereStill(int body) {
        return body >= eaten.length || eaten[body] < 0;
    }

    /** That one is eaten: gone, till a new one comes up. */
    static void eats(ServerLevel level, int body) {
        if (eaten.length == 0) {
            eaten = new int[bodies().size()];
            java.util.Arrays.fill(eaten, -1);
            back = new int[eaten.length];
        }
        eaten[body] = 0;
        back[body] = FoeRules.of(CrawlerKind.KING).lasts(BlackSpaceSheets.CRAWLER_EAT, BODY_BACK);
        level.players().forEach(p -> tell(p, body));
    }

    private static void tell(ServerPlayer player, int body) {
        PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.BODY_EATEN, new Vec3(body, eaten[body], back[body])));
    }

    private static void bodiesBack(ServerLevel level) {
        for (int i = 0; i < eaten.length; i++) {
            if (eaten[i] < 0) {
                continue;
            }
            eaten[i]++;
            if (eaten[i] >= back[i]) {
                Vec3 at = bodies().get(i);
                if (eaten[i] % 3 == 0) {
                    level.sendParticles(new DustParticleOptions(KingCrawler.GORE, 1.3F), at.x, at.y + 0.1, at.z, 5, 0.6, 0.05, 0.25, 0);
                }
                if (eaten[i] == back[i]) {
                    level.playSound(null, at.x, at.y, at.z, KingCrawler.sound("something.se.se_bs_popping"), net.minecraft.sounds.SoundSource.HOSTILE, 0.9F, 0.6F);
                }
                if (eaten[i] >= back[i] + BODY_RISES) {
                    eaten[i] = -1;
                }
            }
        }
    }

    /** For tests: how long ago that one was eaten (ticks), or -1. */
    public static int eatenForTests(int body) {
        return body < eaten.length ? eaten[body] : -1;
    }

    // ---------------------------------------------------------------- the fight

    /** Whether its key is to be won still. */
    private static boolean toFight(ServerPlayer player) {
        return DroppedKeys.at(player, MAP) == null && !BlackSpace.progress(player).keyFound(sequence().index());
    }

    private static void come(ServerLevel level, ServerPlayer near) {
        KingCrawler one = CrawlerEntities.KING.get().create(level);
        if (one == null) {
            return;
        }
        Vec3 at = keyAt();
        one.moveTo(at.x, at.y - KingCrawler.UNDER, at.z, 0, 0);
        one.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null);
        one.setOmoriLevel(one.rules().level(FoePlace.CRAWLER, FoeRules.strongest(fighters(level))));
        one.setHealth(one.getMaxHealth());
        one.comes(at, near);
        level.addFreshEntity(one);
        one.body(level);
        boss = one;
        away = 0;
        fought.clear();
        for (ServerPlayer player : fighters(level)) {
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.CRAWLER, new Vec3(one.getId(), 0, 0)));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().getLevel(Headspace.levelOf(MAP));
        if (level == null || boss == null && level.players().isEmpty()) {
            return;
        }
        bodiesBack(level);
        List<ServerPlayer> there = fighters(level);
        if (boss() == null) {
            boss = null;
            there.stream().filter(p -> toFight(p) && !p.isCreative() && p.position().distanceTo(keyAt()) < NEAR).findFirst().ifPresent(p -> come(level, p));
            return;
        }
        there.forEach(p -> fought.add(p.getUUID()));
        if (there.isEmpty() ? ++away > AWAY_TICKS : (away = 0) > 0) {
            boss.vanish();
            boss = null;
            return;
        }
        boss.bar(there);
        // (Thrown up onto the edge of the ground, where it does not go: off it.)
        for (ServerPlayer player : there) {
            Vec3 in = within(player.position(), 0.4), back = in.subtract(player.position()).multiply(1, 0, 1);
            if (player.onGround() && back.length() > 0.5 && player.tickCount % 5 == 0) {
                Vec3 off = back.normalize();
                player.setDeltaMovement(off.x * 0.5, 0.3, off.z * 0.5);
                player.hurtMarked = true;
            }
        }
    }

    /** It is gone, beaten: what it leaves. */
    static void won(KingCrawler one) {
        ServerLevel level = (ServerLevel) one.level();
        Vec3 at = within(one.position(), 1);
        for (UUID id : fought) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player == null || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != MAP) {
                continue;
            }
            if (!BlackSpace.progress(player).keyFound(sequence().index())) {
                DroppedKeys.drop(player, MAP, at);
            }
            FightRewards.give(player, one.rules().exp(CrawlerKind.EXP), one.rules().clams(CrawlerKind.CLAMS));
        }
        one.playSe("whitespace.knife_drop", 1, 1.3F);
        fought.clear();
        boss = null;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        boss = null;
        fought.clear();
        away = 0;
        eaten = new int[0];
    }
}
