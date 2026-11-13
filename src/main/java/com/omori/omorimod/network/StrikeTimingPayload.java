package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.followup.FollowUps;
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

/**
 * Client -> server: how its player timed one of its FINAL STRIKE's cuts (followup/StrikeTiming: {@code cut}, which one;
 * {@code hit}: its click came as its mark was in the middle of the bar; not: too soon, or not at all), for the server to
 * deal it by (followup/FollowUps#timed).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record StrikeTimingPayload(int cut, boolean hit) implements CustomPacketPayload {

    public static final Type<StrikeTimingPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "strike_timing"));
    public static final StreamCodec<FriendlyByteBuf, StrikeTimingPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StrikeTimingPayload::cut, ByteBufCodecs.BOOL, StrikeTimingPayload::hit, StrikeTimingPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, StrikeTimingPayload::handle);
    }

    private static void handle(StrikeTimingPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                FollowUps.timed(player, payload.cut(), payload.hit());
            }
        });
    }
}
