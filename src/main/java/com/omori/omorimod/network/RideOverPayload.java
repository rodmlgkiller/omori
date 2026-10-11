package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Client -> server: a sequence's ride (BlackSpaceScene: RAFT's raft down RAFT STUMP's river) played to its end, the
 * screen gone black; back to the room now (BlackSpace.rideOver), not before.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record RideOverPayload() implements CustomPacketPayload {

    public static final Type<RideOverPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "ride_over"));
    public static final StreamCodec<ByteBuf, RideOverPayload> STREAM_CODEC = StreamCodec.unit(new RideOverPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                BlackSpace.rideOver(player);
            }
        });
    }
}
