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

/** Server -> client: whether this OMORI has its "Mari?" (following or waiting for it), and whether she is TOAST: its player list shows her. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record MariTabPayload(boolean present, boolean toast) implements CustomPacketPayload {

    public static final Type<MariTabPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "mari_tab"));

    public static final StreamCodec<ByteBuf, MariTabPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, MariTabPayload::present, ByteBufCodecs.BOOL, MariTabPayload::toast, MariTabPayload::new);

    /** Set by the client (MariTabList); never called on a dedicated server. */
    public static Consumer<MariTabPayload> clientHandler = payload -> {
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
