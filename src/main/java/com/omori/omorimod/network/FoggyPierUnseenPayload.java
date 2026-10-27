package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.FoggyPier;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Client -> server: the FOGGY BRIDGE's pier's door of smoke and its walkway out of the player's sight
 * (headspace/FoggyPier#unseen: gone, if it came with "Mari?").
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record FoggyPierUnseenPayload() implements CustomPacketPayload {

    public static final Type<FoggyPierUnseenPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "foggy_pier_unseen"));

    public static final StreamCodec<ByteBuf, FoggyPierUnseenPayload> STREAM_CODEC = StreamCodec.unit(new FoggyPierUnseenPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                FoggyPier.unseen(player);
            }
        });
    }
}
