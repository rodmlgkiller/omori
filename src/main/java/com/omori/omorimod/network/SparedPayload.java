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
 * Server -> that player and whoever sees them: an ulti that would have killed them has not (followup/OneShotGuard). A heart
 * with wings and a halo is seen to break over them, and on their own screen (client/WingedHearts).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SparedPayload(int entityId) implements CustomPacketPayload {

    public static final Type<SparedPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "spared"));

    public static final StreamCodec<FriendlyByteBuf, SparedPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, SparedPayload::entityId, SparedPayload::new);

    /** Set by the client code (keeps client classes out of this common class). */
    public static Consumer<SparedPayload> clientHandler = payload -> {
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
