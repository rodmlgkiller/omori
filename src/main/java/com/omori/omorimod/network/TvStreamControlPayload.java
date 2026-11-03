package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.tvgirl.TvStream;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.Optional;
import java.util.UUID;

/**
 * Client -> server: TV GIRL's TV (tvgirl/TvStream): looked into ({@link #START}: her house, by its id), a channel chosen
 * ({@link #WATCH}: whose; none: the player itself), turned off ({@link #STOP}).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record TvStreamControlPayload(int action, int tv, Optional<UUID> who) implements CustomPacketPayload {

    public static final int START = 0, WATCH = 1, STOP = 2;

    public static final Type<TvStreamControlPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "tv_stream_control"));

    public static final StreamCodec<ByteBuf, TvStreamControlPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TvStreamControlPayload::action,
            ByteBufCodecs.VAR_INT, TvStreamControlPayload::tv,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), TvStreamControlPayload::who,
            TvStreamControlPayload::new);

    public static TvStreamControlPayload start(int tv) {
        return new TvStreamControlPayload(START, tv, Optional.empty());
    }

    public static TvStreamControlPayload watch(Optional<UUID> who) {
        return new TvStreamControlPayload(WATCH, -1, who);
    }

    public static TvStreamControlPayload stop() {
        return new TvStreamControlPayload(STOP, -1, Optional.empty());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                TvStream.control(player, payload);
            }
        });
    }
}
