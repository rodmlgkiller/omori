package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.MailboxShop;
import com.omori.omorimod.headspace.MariShop;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Client -> server: take a shop's {@code index}-th thing, at the price shown ({@code index} -1: the shop closed). The
 * shop: ShopPayload's.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record ShopBuyPayload(String shop, int index, int price) implements CustomPacketPayload {

    /** Its index when the shop is closed. */
    public static final int CLOSED = -1;

    public static final Type<ShopBuyPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "shop_buy"));

    public static final StreamCodec<ByteBuf, ShopBuyPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ShopBuyPayload::shop, ByteBufCodecs.VAR_INT, ShopBuyPayload::index,
            ByteBufCodecs.VAR_INT, ShopBuyPayload::price, ShopBuyPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                switch (payload.shop()) {
                    case ShopPayload.MAILBOX -> {
                        if (payload.index() != CLOSED) MailboxShop.buy(player, payload.index(), payload.price());
                    }
                    case ShopPayload.LEMONADE, ShopPayload.MARI -> {
                        if (payload.index() == CLOSED) {
                            MariShop.closed(player, payload.shop());
                        } else {
                            MariShop.buy(player, payload.shop(), payload.index(), payload.price());
                        }
                    }
                    default -> {
                    }
                }
            }
        });
    }
}
