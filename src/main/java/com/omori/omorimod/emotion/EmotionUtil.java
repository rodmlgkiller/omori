package com.omori.omorimod.emotion;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmEffect;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.network.SyncEmotionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.OmoriStatsApplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/** Read/write access to an entity's emotion. Works on both sides (the client copy is fed by {@link SyncEmotionPayload}). */
public final class EmotionUtil {

    private EmotionUtil() {
    }

    /** Doesn't create the attachment, so asking every mob for its emotion costs nothing. */
    public static Emotion get(Entity entity) {
        return entity.hasData(ModAttachments.EMOTION) ? entity.getData(ModAttachments.EMOTION) : Emotion.NEUTRAL;
    }

    public static boolean hasEmotion(Entity entity, Emotion emotion) {
        return get(entity) == emotion;
    }

    /**
     * OMORI is immune to the AFRAID family (afraid, stressed out); wearing PAPER BAG, to every emotion. "Mari?" and the
     * SOMETHINGS feel none. STRANGER is STRESSED OUT for as long as it stands, whatever is done to it (the user).
     */
    public static boolean canFeel(Entity entity, Emotion emotion) {
        if (entity instanceof Player stranger && com.omori.omorimod.headspace.StrangerPlayer.is(stranger.getUUID())) {
            return emotion == Emotion.STRESSED_OUT;
        }
        if (entity instanceof com.omori.omorimod.headspace.MariEntity || entity instanceof com.omori.omorimod.something.SomethingMob) {
            // "Mari?" feels nothing; nor do the SOMETHINGS.
            return emotion == Emotion.NEUTRAL;
        }
        if (emotion == Emotion.NEUTRAL || !(entity instanceof Player player) || !ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            return true;
        }
        Charm charm = CharmUtil.worn(player);
        return emotion.family() != Emotion.AFRAID && (charm == null || !charm.has(CharmEffect.NO_EMOTION));
    }

    /**
     * Server side: sets the emotion and syncs it. Returns true if it changed; an emotion the entity can't feel
     * (see {@link #canFeel}) is ignored and the current one is kept.
     */
    public static boolean setAndSync(Entity entity, Emotion emotion) {
        if (get(entity) == emotion || !canFeel(entity, emotion)) {
            return false;
        }
        entity.setData(ModAttachments.EMOTION, emotion);
        sync(entity);
        ModSounds.playAt(entity, ModSounds.forEmotion(emotion));
        if (entity instanceof ServerPlayer player) {
            // Emotions change OMORI's stats (see EmotionEffects).
            OmoriStatsApplier.apply(player, false);
        }
        return true;
    }

    /** Server side: sets the emotion even if the entity can't feel it ("Mari?" angry, once), and syncs it. */
    public static void forceAndSync(Entity entity, Emotion emotion) {
        if (get(entity) == emotion) {
            return;
        }
        entity.setData(ModAttachments.EMOTION, emotion);
        sync(entity);
        ModSounds.playAt(entity, ModSounds.forEmotion(emotion));
    }

    /** Server side: back to what they felt before something of the story's made them feel another; nothing heard of it. */
    public static void giveBack(ServerPlayer player, Emotion emotion) {
        if (get(player) == emotion) {
            return;
        }
        player.setData(ModAttachments.EMOTION, emotion);
        sync(player);
        OmoriStatsApplier.apply(player, false);
    }

    /** Sends the entity's emotion to everyone tracking it (and to itself if it is a player). */
    public static void sync(Entity entity) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, SyncEmotionPayload.of(entity));
    }
}
