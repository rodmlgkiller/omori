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

import java.util.List;
import java.util.function.Consumer;

/**
 * Server -> client: lines said, one after the other in OMORI's message box, each waiting for the player (a speaker's
 * lang key or "", the line's lang key).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record DialoguePayload(List<Line> lines) implements CustomPacketPayload {

    public record Line(String speaker, String text) {
        static final StreamCodec<FriendlyByteBuf, Line> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Line::speaker, ByteBufCodecs.STRING_UTF8, Line::text, Line::new);
    }

    public static final Type<DialoguePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "dialogue"));
    public static final StreamCodec<FriendlyByteBuf, DialoguePayload> STREAM_CODEC = StreamCodec.composite(
            Line.CODEC.apply(ByteBufCodecs.list()), DialoguePayload::lines, DialoguePayload::new);

    /** Set by the client code. */
    public static Consumer<List<Line>> clientHandler = lines -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.accept(payload.lines()));
    }
}
