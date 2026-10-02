package com.omori.omorimod.emotion;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.network.SyncEmotionPayload;
import net.minecraft.world.entity.Entity;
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

    /** Server side: sets the emotion and syncs it. Returns true if it changed. */
    public static boolean setAndSync(Entity entity, Emotion emotion) {
        if (get(entity) == emotion) {
            return false;
        }
        entity.setData(ModAttachments.EMOTION, emotion);
        sync(entity);
        return true;
    }

    /** Sends the entity's emotion to everyone tracking it (and to itself if it is a player). */
    public static void sync(Entity entity) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, SyncEmotionPayload.of(entity));
    }
}
