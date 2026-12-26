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

/** That player comes out of the black door over it (fear/FearExit), lying at {@code door} (its y): in it {@code hold} ticks first. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public record FearExitPayload(int entityId, int hold, double door) implements CustomPacketPayload {

    public static final Type<FearExitPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "fear_exit"));
    public static final StreamCodec<FriendlyByteBuf, FearExitPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FearExitPayload::entityId, ByteBufCodecs.VAR_INT, FearExitPayload::hold,
            ByteBufCodecs.DOUBLE, FearExitPayload::door, FearExitPayload::new);

    /** Set by the client code. */
    public static Consumer<FearExitPayload> clientHandler = payload -> {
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
