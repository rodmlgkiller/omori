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
 * Server -> a player in the fear of drowning's well as the fight goes on a stage (fear/FearArena): the screen black, going
 * so in {@code in} ticks, staying {@code hold}, coming back in {@code out} (client/FearBlackout).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record FearBlackoutPayload(int in, int hold, int out) implements CustomPacketPayload {

    public static final Type<FearBlackoutPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "fear_blackout"));
    public static final StreamCodec<FriendlyByteBuf, FearBlackoutPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FearBlackoutPayload::in, ByteBufCodecs.VAR_INT, FearBlackoutPayload::hold,
            ByteBufCodecs.VAR_INT, FearBlackoutPayload::out, FearBlackoutPayload::new);

    /** Set by the client code. */
    public static Consumer<FearBlackoutPayload> clientHandler = payload -> {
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
