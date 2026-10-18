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
 * Server -> client: an OMORI (by its entity id) holding KITE KID's kite up, opened (falling from high up), or folding it
 * away again (headspace/Kite): its left arm up, the kite over it (client/KiteClient).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record KitePayload(int entity, boolean out) implements CustomPacketPayload {

    public static final Type<KitePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "kite"));

    public static final StreamCodec<ByteBuf, KitePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, KitePayload::entity, ByteBufCodecs.BOOL, KitePayload::out, KitePayload::new);

    /** Set by the client (KiteClient); never called on a dedicated server. */
    public static Consumer<KitePayload> clientHandler = payload -> {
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
