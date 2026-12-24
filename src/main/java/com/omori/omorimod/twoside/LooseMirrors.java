package com.omori.omorimod.twoside;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.network.BlackSpaceEffectPayload;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * The OMORI?s out of an egg (MirrorEggItem; the user, 2026-12-24: "hacer 2 versiones y ponerlas en el creative tab"): anywhere, as
 * whoever used it is, after any player near it. Beaten, glass, and nothing else of it; nobody near for ALONE ticks, or the world
 * closed: gone (it is a player to the game: nothing of it is saved).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class LooseMirrors {

    /** How far it sees, how far its bar is shown (blocks); how long before it fights, and alone (ticks); how many at most. */
    private static final double SEES = 40, BAR = 48, NEAR = 128;
    private static final int STANDS = 24, ALONE = 1200;
    public static final int MOST = 6;

    private static final class One {
        final MirrorOmori mirror;
        final ServerBossEvent bar = new ServerBossEvent(Component.literal(MirrorOmori.NAME), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_12);
        int since, alone;

        One(MirrorOmori mirror) {
            this.mirror = mirror;
        }

        void gone() {
            bar.removeAllPlayers();
            TestPlayers.leave(mirror);
        }
    }

    private static final List<One> ONES = new ArrayList<>();

    private LooseMirrors() {
    }

    public static List<MirrorOmori> all() {
        return ONES.stream().map(o -> o.mirror).filter(m -> !m.isRemoved()).toList();
    }

    /** One there, or null: there are {@link #MOST} already. */
    @javax.annotation.Nullable
    public static MirrorOmori put(ServerPlayer of, Vec3 at, float yaw, MirrorOmori.Version version) {
        if (ONES.size() >= MOST) {
            return null;
        }
        MirrorOmori mirror = MirrorOmori.of(of, at, yaw, version, true);
        ONES.add(new One(mirror));
        MirrorFight.se(mirror, "blackspace.se.se_bs_ghost_appear", 1.4F, 0.7F);
        return mirror;
    }

    static List<ServerPlayer> foes(MirrorOmori of) {
        return of.serverLevel().players().stream().filter(p -> !MirrorOmori.is(p) && p.isAlive() && !p.isSpectator() && !p.isCreative() && !OmoriDefeat.active(p)
                && p.distanceToSqr(of) < SEES * SEES).toList();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (One one : List.copyOf(ONES)) {
            ServerLevel level = one.mirror.serverLevel();
            one.alone = level.players().stream().anyMatch(p -> !MirrorOmori.is(p) && p.distanceToSqr(one.mirror) < NEAR * NEAR) ? 0 : one.alone + 1;
            if (one.mirror.isRemoved() || one.alone > ALONE) {
                ONES.remove(one);
                one.gone();
                continue;
            }
            if (++one.since == STANDS) {
                one.mirror.fights(true);
                MirrorFight.se(one.mirror, "blackspace.se.se_bs_shocking", 1.2F, 1.1F);
            }
            one.bar.setProgress(Mth.clamp(one.mirror.getHealth() / one.mirror.getMaxHealth(), 0, 1));
            for (ServerPlayer player : List.copyOf(one.bar.getPlayers())) {
                if (player.isRemoved() || player.level() != level || player.distanceToSqr(one.mirror) > BAR * BAR) {
                    one.bar.removePlayer(player);
                }
            }
            level.players().stream().filter(p -> !MirrorOmori.is(p) && p.distanceToSqr(one.mirror) < BAR * BAR && !one.bar.getPlayers().contains(p)).forEach(one.bar::addPlayer);
        }
    }

    /** (Its body gone once this tick is: it is in the middle of a hit.) */
    static void shattered(MirrorOmori mirror) {
        MirrorFight.glass(mirror);
        PacketDistributor.sendToPlayersNear(mirror.serverLevel(), null, mirror.getX(), mirror.getY(), mirror.getZ(), 96,
                new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.MIRROR_SHATTERS, mirror.position()));
        mirror.server.tell(new TickTask(mirror.server.getTickCount(), () -> ONES.stream().filter(o -> o.mirror == mirror).findFirst().ifPresent(one -> {
            ONES.remove(one);
            one.gone();
        })));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onServerStopping(ServerStoppingEvent event) {
        List.copyOf(ONES).forEach(One::gone);
        ONES.clear();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ONES.clear();
    }
}
