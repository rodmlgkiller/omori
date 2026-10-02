package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client: the emotion of entity {@code entityId}, mirrored into that entity's client-side attachment. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SyncEmotionPayload(int entityId, Emotion emotion) implements CustomPacketPayload {

    public static final Type<SyncEmotionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sync_emotion"));

    public static final StreamCodec<FriendlyByteBuf, SyncEmotionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SyncEmotionPayload::entityId,
            Emotion.STREAM_CODEC, SyncEmotionPayload::emotion,
            SyncEmotionPayload::new);

    public static SyncEmotionPayload of(Entity entity) {
        return new SyncEmotionPayload(entity.getId(), EmotionUtil.get(entity));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, SyncEmotionPayload::handle);
    }

    private static void handle(SyncEmotionPayload payload, IPayloadContext context) {
        Entity entity = context.player().level().getEntity(payload.entityId());
        if (entity != null) {
            entity.setData(ModAttachments.EMOTION, payload.emotion());
        }
    }
}
