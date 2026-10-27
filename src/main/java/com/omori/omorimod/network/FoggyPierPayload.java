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
 * Server -> client: how far the player has come on the FOGGY BRIDGE's pier with "Mari?" (headspace/FoggyPier.Stage's
 * ordinal): which of its walkways are there for it, the figure on its platform (client/FoggyPierClient).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record FoggyPierPayload(int stage) implements CustomPacketPayload {

    public static final Type<FoggyPierPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "foggy_pier"));

    public static final StreamCodec<ByteBuf, FoggyPierPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FoggyPierPayload::stage, FoggyPierPayload::new);

    /** Set by the client (FoggyPierClient); never called on a dedicated server. */
    public static Consumer<FoggyPierPayload> clientHandler = payload -> {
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
