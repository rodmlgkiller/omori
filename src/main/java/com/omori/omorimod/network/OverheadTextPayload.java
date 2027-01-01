package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Server -> whoever sees {@code entityId} (message/OverheadText): a line ({@code text}) typed out over it; for
 * {@code blinkTicks} its skin blinks, its colours turned inside out (client/SuccumbBlink).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record OverheadTextPayload(int entityId, Component text, int blinkTicks) implements CustomPacketPayload {

    public static final Type<OverheadTextPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "overhead_text"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OverheadTextPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OverheadTextPayload::entityId,
            ComponentSerialization.STREAM_CODEC, OverheadTextPayload::text,
            ByteBufCodecs.VAR_INT, OverheadTextPayload::blinkTicks,
            OverheadTextPayload::new);

    /** Set by the client code. */
    public static Consumer<OverheadTextPayload> clientHandler = payload -> {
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
