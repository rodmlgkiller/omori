package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Server -> client: "Mari?"'s JAM PACKETS hit the player: jam all over its screen for a while (client/JamOverlay). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record MariJamPayload() implements CustomPacketPayload {

    public static final Type<MariJamPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "mari_jam"));
    public static final StreamCodec<ByteBuf, MariJamPayload> STREAM_CODEC = StreamCodec.unit(new MariJamPayload());

    /** Set by the client (JamOverlay); never called on a dedicated server. */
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
