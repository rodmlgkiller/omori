package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Server -> client: an omori player just arrived in WHITE SPACE: play OMORI's "Welcome to White Space" intro. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record WhiteSpaceIntroPayload() implements CustomPacketPayload {

    public static final WhiteSpaceIntroPayload INSTANCE = new WhiteSpaceIntroPayload();

    public static final Type<WhiteSpaceIntroPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "white_space_intro"));

    public static final StreamCodec<FriendlyByteBuf, WhiteSpaceIntroPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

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
