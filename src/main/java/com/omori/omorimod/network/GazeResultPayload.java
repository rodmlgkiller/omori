package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.stalker.SomethingStalker;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** An OMORI's client -> server: how its game of not looking at SOMETHING ended. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record GazeResultPayload(boolean won) implements CustomPacketPayload {

    public static final Type<GazeResultPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "gaze_result"));
    public static final StreamCodec<FriendlyByteBuf, GazeResultPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, GazeResultPayload::won, GazeResultPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, GazeResultPayload::handle);
    }

    private static void handle(GazeResultPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            SomethingStalker.played(player, payload.won());
        }
    }
}
