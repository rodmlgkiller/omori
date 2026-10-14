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
 * Server -> client: the Vast Forest's story (headspace/ForestStory): how far it has come ({@code stage}, its
 * ordinal), and a beat to play ({@code beat}: its lines and cinematic, client/ForestStoryClient; "fx:..." an effect
 * only; empty: just the stage); whether "Mari?" has appeared ({@code mari}: the glitches spread from then on).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record StoryPayload(String beat, int stage, boolean mari) implements CustomPacketPayload {

    public static final Type<StoryPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "story"));

    public static final StreamCodec<FriendlyByteBuf, StoryPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, StoryPayload::beat, ByteBufCodecs.VAR_INT, StoryPayload::stage, ByteBufCodecs.BOOL, StoryPayload::mari, StoryPayload::new);

    /** Set by the client (ForestStoryClient); never called on a dedicated server. */
    public static Consumer<StoryPayload> clientHandler = payload -> {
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
