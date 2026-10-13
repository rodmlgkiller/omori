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
 * Server -> whoever sees {@code entityId} in the fear of drowning's well: a black hand {@code holding} it (or letting
 * go), from where it pulls it to ({@code x, y, z}: the floor, or a black rock in the wall); for the one held, the keys
 * to press to get free, in turn ({@code keys}: letters, ' ' for SPACE; fear/FearArena, client/FearHands,
 * client/FearStruggleScreen).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record FearGrabPayload(int entityId, boolean holding, double x, double y, double z, String keys) implements CustomPacketPayload {

    public static final Type<FearGrabPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "fear_grab"));
    public static final StreamCodec<FriendlyByteBuf, FearGrabPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FearGrabPayload::entityId, ByteBufCodecs.BOOL, FearGrabPayload::holding,
            ByteBufCodecs.DOUBLE, FearGrabPayload::x, ByteBufCodecs.DOUBLE, FearGrabPayload::y, ByteBufCodecs.DOUBLE, FearGrabPayload::z,
            ByteBufCodecs.STRING_UTF8, FearGrabPayload::keys, FearGrabPayload::new);

    /** Set by the client code. */
    public static Consumer<FearGrabPayload> clientHandler = payload -> {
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
