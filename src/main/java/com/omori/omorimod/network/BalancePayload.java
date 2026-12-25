package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Server -> the OMORI that got out of SOMETHING's sight: its balance game starts ({@code start}, with its {@code seed}),
 * or is called off (stalker/SomethingStalker, client/BalanceScreen).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record BalancePayload(boolean start, long seed) implements CustomPacketPayload {

    public static final Type<BalancePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "balance"));
    public static final StreamCodec<FriendlyByteBuf, BalancePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, BalancePayload::start, ByteBufCodecs.VAR_LONG, BalancePayload::seed, BalancePayload::new);

    /** Set by the client code. */
    public static Consumer<BalancePayload> clientHandler = payload -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.accept(payload));
    }
}
