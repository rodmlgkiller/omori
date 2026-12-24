package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.spider.SpiderNest;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * One of SPIDER's small spiders on this OMORI's face (spider/SmallSpider): to its client, which one and how many times it has
 * been clicked so far ({@link #OFF}: off it); from it, a click on it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SpiderOnPayload(int spider, int clicks) implements CustomPacketPayload {

    public static final int OFF = -1;
    public static final Type<SpiderOnPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "spider_on"));
    public static final StreamCodec<FriendlyByteBuf, SpiderOnPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SpiderOnPayload::spider, ByteBufCodecs.INT, SpiderOnPayload::clicks, SpiderOnPayload::new);

    /** Set by the client. */
    public static Consumer<SpiderOnPayload> clientHandler = payload -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playBidirectional(TYPE, STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                SpiderNest.clicked(player, payload.spider());
            } else {
                clientHandler.accept(payload);
            }
        });
    }
}
