package com.omori.omorimod.network;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.tvgirl.ExecutorData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Server -> client: the player's own TV GIRL'S REMOTE EXECUTOR (ModAttachments.TV_GIRL), as kept. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record ExecutorPayload(ExecutorData data) implements CustomPacketPayload {

    public static final Type<ExecutorPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "executor"));

    public static final StreamCodec<ByteBuf, ExecutorPayload> STREAM_CODEC = ExecutorData.STREAM_CODEC.map(ExecutorPayload::new, ExecutorPayload::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.player().setData(ModAttachments.TV_GIRL, payload.data()));
    }
}
