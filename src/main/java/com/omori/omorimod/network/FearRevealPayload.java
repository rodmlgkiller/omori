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
 * Server -> a player a fear shows itself to (fear/FearArena: the fear of heights up the stairs behind, the fear of spiders
 * dropping out of the dark, or coming down behind it): its camera turned to the fear {@code fearId} ({@code turnFrom}
 * ticks in, over {@code turnTicks}) and kept on it for {@code ticks}; the screen shaking at {@code scareAt} (-1: not;
 * client/FearRevealClient).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record FearRevealPayload(int fearId, int ticks, int turnFrom, int turnTicks, int scareAt) implements CustomPacketPayload {

    public static final Type<FearRevealPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "fear_reveal"));
    public static final StreamCodec<FriendlyByteBuf, FearRevealPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FearRevealPayload::fearId, ByteBufCodecs.VAR_INT, FearRevealPayload::ticks,
            ByteBufCodecs.VAR_INT, FearRevealPayload::turnFrom, ByteBufCodecs.VAR_INT, FearRevealPayload::turnTicks,
            ByteBufCodecs.INT, FearRevealPayload::scareAt, FearRevealPayload::new);

    /** Set by the client code. */
    public static Consumer<FearRevealPayload> clientHandler = payload -> {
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
