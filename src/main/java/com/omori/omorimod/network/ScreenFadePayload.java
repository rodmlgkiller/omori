package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Server -> client: a way to another map taken (headspace/Headspace): the screen fades to black over {@code ticks},
 * the player standing still, as OMORI's map changes; it is taken there then, and the screen fades back in on arrival
 * (client/HeadspaceClient).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record ScreenFadePayload(int ticks) implements CustomPacketPayload {

    public static final Type<ScreenFadePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "screen_fade"));

    public static final StreamCodec<ByteBuf, ScreenFadePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ScreenFadePayload::ticks, ScreenFadePayload::new);

    /** Set by the client (HeadspaceClient); never called on a dedicated server. */
    public static Consumer<ScreenFadePayload> clientHandler = payload -> {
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
