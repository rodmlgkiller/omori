package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Server -> client: what this client's player has of what comes after STRANGER (stairs/HandStairs): it beaten, and the KEY
 * at the hall's far end; and whether they are {@code up} the staircase now (the white, and NEIGHBOR'S ROOM). The client
 * registers itself in {@link #clientHandler}.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record HandStairsPayload(boolean beaten, boolean key, boolean up) implements CustomPacketPayload {

    public static final Type<HandStairsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "hand_stairs"));

    public static final StreamCodec<FriendlyByteBuf, HandStairsPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, p) -> {
                buffer.writeBoolean(p.beaten);
                buffer.writeBoolean(p.key);
                buffer.writeBoolean(p.up);
            },
            buffer -> new HandStairsPayload(buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean()));

    /** Set by the client (client/stairs/HandStairsClient); never called on a dedicated server. */
    public static Consumer<HandStairsPayload> clientHandler = payload -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientHandler.accept(payload)));
    }
}
