package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Server -> client: how far BASIL's house, its cave and the way there have changed (headspace/BasilStage: 0, 1 or 2).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record BasilStagePayload(int stage) implements CustomPacketPayload {

    public static final Type<BasilStagePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "basil_stage"));

    public static final StreamCodec<ByteBuf, BasilStagePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BasilStagePayload::stage, BasilStagePayload::new);

    /** Set by the client (BasilStageClient); never called on a dedicated server. */
    public static Consumer<BasilStagePayload> clientHandler = payload -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.accept(payload));
    }
}
