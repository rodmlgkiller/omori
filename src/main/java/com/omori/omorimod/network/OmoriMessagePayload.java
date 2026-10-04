package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.Optional;
import java.util.function.Consumer;

/** Server -> client: a line for OMORI's message box (see OmoriMessages), with who says it, if anyone. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record OmoriMessagePayload(Optional<Component> speaker, Component text) implements CustomPacketPayload {

    public static final Type<OmoriMessagePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "message"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OmoriMessagePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), OmoriMessagePayload::speaker,
            ComponentSerialization.STREAM_CODEC, OmoriMessagePayload::text,
            OmoriMessagePayload::new);

    /** Set by the client code. */
    public static Consumer<OmoriMessagePayload> clientHandler = payload -> {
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
