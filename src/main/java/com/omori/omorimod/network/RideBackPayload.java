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
 * Client -> server: a sequence's ride (BlackSpaceScene) going down its river again from its start (RAFT STUMP's second
 * time): OMORI, under its camera, back to where it is watched from first (BlackSpace.rideBack), not walked there.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record RideBackPayload() implements CustomPacketPayload {

    public static final Type<RideBackPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "ride_back"));
    public static final StreamCodec<ByteBuf, RideBackPayload> STREAM_CODEC = StreamCodec.unit(new RideBackPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                BlackSpace.rideBack(player);
            }
        });
    }
}
