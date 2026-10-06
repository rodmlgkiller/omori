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
 * Server -> client: an omori player just arrived in WHITE SPACE: play OMORI's arrival, the long first one (map 999's
 * first page, then the camera coming down to OMORI) if {@code first}, else the short "Welcome to White Space" one.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record WhiteSpaceIntroPayload(boolean first) implements CustomPacketPayload {

    public static final Type<WhiteSpaceIntroPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "white_space_intro"));

    public static final StreamCodec<FriendlyByteBuf, WhiteSpaceIntroPayload> STREAM_CODEC =
            ByteBufCodecs.BOOL.<FriendlyByteBuf>cast().map(WhiteSpaceIntroPayload::new, WhiteSpaceIntroPayload::first);

    /** Set by the client code. */
    public static Consumer<WhiteSpaceIntroPayload> clientHandler = payload -> {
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
