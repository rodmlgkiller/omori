package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Server -> client: the omori player has looked at the four things of WHITE SPACE: OMORI's knife falls somewhere
 * (the rumble, the shake, the knife's sound, "Something fell nearby."; client/KnifeFallScene).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record KnifeFallPayload() implements CustomPacketPayload {

    public static final KnifeFallPayload INSTANCE = new KnifeFallPayload();

    public static final Type<KnifeFallPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "knife_fall"));

    public static final StreamCodec<FriendlyByteBuf, KnifeFallPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    /** Set by the client code. */
    public static Runnable clientHandler = () -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.run());
    }
}
