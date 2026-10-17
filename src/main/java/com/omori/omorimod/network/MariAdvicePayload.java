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

import java.util.List;
import java.util.function.Consumer;

/**
 * Server -> client, as "Mari?" is talked to: her ADVICE for that player now (headspace/MariAdvice: what to do next to go
 * on with the story), said if it is asked for.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record MariAdvicePayload(List<Component> lines, boolean shop) implements CustomPacketPayload {

    public static final Type<MariAdvicePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "mari_advice"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MariAdvicePayload> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.TRUSTED_STREAM_CODEC.apply(ByteBufCodecs.list()), MariAdvicePayload::lines,
            ByteBufCodecs.BOOL, MariAdvicePayload::shop, MariAdvicePayload::new);

    /** Set by the client (WhiteSpaceSceneScreen); never called on a dedicated server. */
    public static Consumer<MariAdvicePayload> clientHandler = payload -> {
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
