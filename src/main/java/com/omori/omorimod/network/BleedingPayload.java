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
 * Server -> clients that see the entity: it is BLEEDING for {@code ticks} more (0 = not any more). Minecraft only tells
 * clients about their own player's effects, so this lets omori players see its heart over those that bleed
 * (client/BleedingMarkers; effect/BleedingSync sends it).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record BleedingPayload(int entityId, int ticks) implements CustomPacketPayload {

    public static final Type<BleedingPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "bleeding"));

    public static final StreamCodec<FriendlyByteBuf, BleedingPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BleedingPayload::entityId,
            ByteBufCodecs.VAR_INT, BleedingPayload::ticks,
            BleedingPayload::new);

    /** Set by the client code (keeps client classes out of this common class). */
    public static Consumer<BleedingPayload> clientHandler = payload -> {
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
