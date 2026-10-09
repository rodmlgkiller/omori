package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.MailboxShop;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Client -> server: take the MAILBOX shop's {@code index}-th thing, at the price shown. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record ShopBuyPayload(int index, int price) implements CustomPacketPayload {

    public static final Type<ShopBuyPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "shop_buy"));

    public static final StreamCodec<ByteBuf, ShopBuyPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ShopBuyPayload::index, ByteBufCodecs.VAR_INT, ShopBuyPayload::price, ShopBuyPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                MailboxShop.buy(player, payload.index(), payload.price());
            }
        });
    }
}
