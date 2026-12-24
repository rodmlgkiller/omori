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
 * Server -> the OMORI SOMETHING watches: how afraid of it it is (0 to 1); {@code full}: at its fullest, it is being taken
 * (stalker/SomethingStalker, client/SomethingStalkerClient).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record StalkFearPayload(float fear, boolean full) implements CustomPacketPayload {

    public static final Type<StalkFearPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "stalk_fear"));
    public static final StreamCodec<FriendlyByteBuf, StalkFearPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, StalkFearPayload::fear, ByteBufCodecs.BOOL, StalkFearPayload::full, StalkFearPayload::new);

    /** Set by the client code. */
    public static Consumer<StalkFearPayload> clientHandler = payload -> {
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
