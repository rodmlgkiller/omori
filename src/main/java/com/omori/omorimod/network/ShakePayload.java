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
 * Server -> a non-omori player hit by a skill: its camera shakes from side to side, like OMORI's screen on a hit
 * (the "doShake" of its battle animations).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record ShakePayload() implements CustomPacketPayload {

    public static final ShakePayload INSTANCE = new ShakePayload();

    public static final Type<ShakePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "shake"));

    public static final StreamCodec<FriendlyByteBuf, ShakePayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    /** Set by the client code (keeps client classes out of this common class). */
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
