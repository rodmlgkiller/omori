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
 * Server -> whoever sees {@code entityId} in the fear of drowning's well: the black hands from the bottom of the water
 * ({@code bottom}, its y) {@code holding} it, or letting go (fear/FearArena; client/FearHands).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record FearHandsPayload(int entityId, boolean holding, int bottom) implements CustomPacketPayload {

    public static final Type<FearHandsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "fear_hands"));
    public static final StreamCodec<FriendlyByteBuf, FearHandsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FearHandsPayload::entityId, ByteBufCodecs.BOOL, FearHandsPayload::holding,
            ByteBufCodecs.VAR_INT, FearHandsPayload::bottom, FearHandsPayload::new);

    /** Set by the client code. */
    public static Consumer<FearHandsPayload> clientHandler = payload -> {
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
