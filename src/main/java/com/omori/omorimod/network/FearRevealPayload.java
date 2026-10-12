package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Server -> a player come down to the fear of heights' landing (fear/FearArena): something behind, up the stairs; its
 * camera turned up to the fear {@code fearId} and kept on it for {@code ticks} (client/FearRevealClient).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record FearRevealPayload(int fearId, int ticks) implements CustomPacketPayload {

    public static final Type<FearRevealPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "fear_reveal"));
    public static final StreamCodec<FriendlyByteBuf, FearRevealPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FearRevealPayload::fearId, ByteBufCodecs.VAR_INT, FearRevealPayload::ticks, FearRevealPayload::new);

    /** Set by the client code. */
    public static Consumer<FearRevealPayload> clientHandler = payload -> {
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
