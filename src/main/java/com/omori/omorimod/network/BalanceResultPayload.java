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

/** An OMORI's client -> server: how its balance game against SOMETHING ended. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record BalanceResultPayload(boolean won) implements CustomPacketPayload {

    public static final Type<BalanceResultPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "balance_result"));
    public static final StreamCodec<FriendlyByteBuf, BalanceResultPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, BalanceResultPayload::won, BalanceResultPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, BalanceResultPayload::handle);
    }

    private static void handle(BalanceResultPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            SomethingStalker.played(player, payload.won());
        }
    }
}
