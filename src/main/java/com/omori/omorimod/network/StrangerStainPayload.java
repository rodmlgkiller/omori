package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.stranger.StrangerStain;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Server -> one client: the black STRANGER left on the floor for that player (stranger/StrangerStain), or that there is none. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record StrangerStainPayload(StrangerStain stain) implements CustomPacketPayload {

    public static final Type<StrangerStainPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "stranger_stain"));
    public static final StreamCodec<FriendlyByteBuf, StrangerStainPayload> STREAM_CODEC =
            StreamCodec.composite(StrangerStain.STREAM_CODEC, StrangerStainPayload::stain, StrangerStainPayload::new);

    /** The client's copy: its own player's. */
    private static StrangerStain client = StrangerStain.NONE;

    /** Client: this player's (NONE: none). */
    public static StrangerStain client() {
        return client;
    }

    /** Client: forgotten with the world. */
    public static void clientClear() {
        client = StrangerStain.NONE;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> client = payload.stain()));
    }
}
