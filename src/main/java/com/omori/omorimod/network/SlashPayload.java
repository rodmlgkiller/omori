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

import java.util.function.IntConsumer;

/**
 * Server -> client: an omori player swung its knife at entity {@code entityId}; show OMORI's slash on it (and over
 * the whole screen if it is the local player). The client registers itself in {@link #clientHandler}.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SlashPayload(int entityId) implements CustomPacketPayload {

    public static final Type<SlashPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "slash"));

    public static final StreamCodec<FriendlyByteBuf, SlashPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.<FriendlyByteBuf>cast().map(SlashPayload::new, SlashPayload::entityId);

    /** Set by the client (SlashEffects); never called on a dedicated server. */
    public static IntConsumer clientHandler = entityId -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.accept(payload.entityId()));
    }
}
