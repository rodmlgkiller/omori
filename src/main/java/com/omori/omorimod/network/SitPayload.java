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
 * Server -> client: an OMORI sitting down on the ground, or up again (sit/Sitting), told to it and to those who see it
 * (client/SitClient poses it).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SitPayload(int entity, boolean sitting) implements CustomPacketPayload {

    public static final Type<SitPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sit"));

    public static final StreamCodec<ByteBuf, SitPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SitPayload::entity, ByteBufCodecs.BOOL, SitPayload::sitting, SitPayload::new);

    /** Set by the client (SitClient); never called on a dedicated server. */
    public static Consumer<SitPayload> clientHandler = payload -> {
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
