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
 * Server -> clients that see the entity: it is VULNERABLE for {@code ticks} more (0 = not any more; {@code struck}: the
 * hit it was waiting for has just landed on it, right in the HEART). Minecraft only tells clients about their own
 * player's effects, so this lets omori players see its broken heart over those whose guard is down
 * (client/VulnerableMarkers; effect/VulnerableSync and effect/Vulnerable send it).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record VulnerablePayload(int entityId, int ticks, boolean struck) implements CustomPacketPayload {

    public static final Type<VulnerablePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "vulnerable"));

    public static final StreamCodec<FriendlyByteBuf, VulnerablePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, VulnerablePayload::entityId,
            ByteBufCodecs.VAR_INT, VulnerablePayload::ticks,
            ByteBufCodecs.BOOL, VulnerablePayload::struck,
            VulnerablePayload::new);

    /** Set by the client code (keeps client classes out of this common class). */
    public static Consumer<VulnerablePayload> clientHandler = payload -> {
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
