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
 * Server -> whoever sees {@code entityId}, an OMORI a fear takes from the overworld to its fight (fear/WorldFears): which
 * fear ({@code kind}, HsFear.Kind's ordinal), where its hand comes out of ({@code x, y, z}), how many ticks it reaches
 * for it and how many it holds it after (client/WorldFearClient). {@code reach} less than 0: it is over.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record FearTakesPayload(int entityId, int kind, double x, double y, double z, long times) implements CustomPacketPayload {

    public FearTakesPayload(int entityId, int kind, double x, double y, double z, int reach, int holds) {
        this(entityId, kind, x, y, z, (long) reach << 32 | holds);
    }

    public static FearTakesPayload over(int entityId) {
        return new FearTakesPayload(entityId, 0, 0, 0, 0, -1, 0);
    }

    public int reach() {
        return (int) (times >> 32);
    }

    public int holds() {
        return (int) times;
    }

    public static final Type<FearTakesPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "fear_takes"));
    public static final StreamCodec<FriendlyByteBuf, FearTakesPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FearTakesPayload::entityId, ByteBufCodecs.VAR_INT, FearTakesPayload::kind,
            ByteBufCodecs.DOUBLE, FearTakesPayload::x, ByteBufCodecs.DOUBLE, FearTakesPayload::y, ByteBufCodecs.DOUBLE, FearTakesPayload::z,
            ByteBufCodecs.VAR_LONG, FearTakesPayload::times, FearTakesPayload::new);

    /** Set by the client code. */
    public static Consumer<FearTakesPayload> clientHandler = payload -> {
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
