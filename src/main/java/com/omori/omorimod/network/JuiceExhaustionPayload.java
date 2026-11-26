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
 * Server -> everyone who sees it: that entity has JUICE EXHAUSTION for {@code ticks} more (0: no longer), for its heart
 * over it (effect/JuiceExhaustion; client/JuiceExhaustionMarkers); {@code taken}: what was to give it HEART back has just
 * gone to its JUICE instead (its heart beats; its time left is not said then).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record JuiceExhaustionPayload(int entityId, int ticks, boolean taken) implements CustomPacketPayload {

    public static final Type<JuiceExhaustionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "juice_exhaustion"));
    public static final StreamCodec<FriendlyByteBuf, JuiceExhaustionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, JuiceExhaustionPayload::entityId,
            ByteBufCodecs.VAR_INT, JuiceExhaustionPayload::ticks,
            ByteBufCodecs.BOOL, JuiceExhaustionPayload::taken,
            JuiceExhaustionPayload::new);

    /** Set by the client (client/JuiceExhaustionMarkers); never called on a dedicated server. */
    public static Consumer<JuiceExhaustionPayload> clientHandler = payload -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientHandler.accept(payload)));
    }
}
