package com.omori.omorimod.event;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.AvatarPayload;
import com.omori.omorimod.network.SyncClassPayload;
import com.omori.omorimod.network.SyncEmotionPayload;
import com.omori.omorimod.stats.OmoriStatsApplier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Re-sends class, emotion, juice, OMORI EXP, charms, skills, the POCKET, the HANGMAN KEYS, CLAMS, the battle state and
 * what HECTOR tells to clients whenever their copy may be missing or stale (logging in, respawning, changing dimension:
 * the client's player is a new one then).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SyncEvents {

    private SyncEvents() {
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Re-reads the stats table, which may have changed while the player was away.
            OmoriStatsApplier.apply(player, false);
            syncPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        // The attachments themselves are copied by NeoForge (copyOnDeath); only the client copy needs refreshing.
        if (event.getEntity() instanceof ServerPlayer player) {
            if (event.isWasDeath()) {
                // Like health, juice comes back full after dying (its maximum was kept by copyOnDeath).
                player.setData(ModAttachments.JUICE, JuiceUtil.get(player).refilled());
            }
            // The new player entity needs the stat modifiers; after dying it also starts with full HEART.
            OmoriStatsApplier.apply(player, event.isWasDeath());
            syncPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncPlayer(player);
        }
    }

    /** An entity that comes into view of a player also needs its data on that client. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer watcher)) {
            return;
        }
        if (event.getTarget() instanceof ServerPlayer target) {
            PacketDistributor.sendToPlayer(watcher, SyncClassPayload.of(target));
            PacketDistributor.sendToPlayer(watcher, AvatarPayload.of(target));
        }
        // Client entities start out NEUTRAL, so only the others need a packet.
        if (EmotionUtil.get(event.getTarget()) != Emotion.NEUTRAL) {
            PacketDistributor.sendToPlayer(watcher, SyncEmotionPayload.of(event.getTarget()));
        }
    }

    private static void syncPlayer(ServerPlayer player) {
        ClassUtil.sync(player);
        EmotionUtil.sync(player);
        JuiceUtil.sync(player);
        OmoriExp.sync(player);
        CharmUtil.sync(player);
        SkillUtil.sync(player);
        PocketUtil.sync(player);
        AvatarPayload.sync(player);
        com.omori.omorimod.hangman.Hangman.sync(player);
        com.omori.omorimod.clams.ClamsUtil.sync(player);
        com.omori.omorimod.battle.OmoriBattle.sync(player);
        com.omori.omorimod.network.HectorPayload.sync(player);
        com.omori.omorimod.tvgirl.RemoteExecutor.sync(player);
        com.omori.omorimod.stranger.StrangerStain.sync(player);
    }
}
