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
import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * Server -> client: lines said, one after the other in OMORI's message box, each waiting for the player (a speaker's
 * lang key or "", the line's lang key); then maybe a question with its choices, answered by one of its replies.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record DialoguePayload(List<Line> lines, Optional<Ask> ask) implements CustomPacketPayload {

    public record Line(String speaker, String text) {
        static final StreamCodec<FriendlyByteBuf, Line> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Line::speaker, ByteBufCodecs.STRING_UTF8, Line::text, Line::new);
    }

    /**
     * A question, its choices (lang keys), those that just end it, and the replies one of which answers the others; or,
     * answerTo set (a BLACK SPACE event, "map:x,y"), the choice sent back for the server to answer (DialogueChoicePayload).
     */
    public record Ask(Line question, List<String> choices, List<Integer> ends, List<Line> replies, String answerTo) {
        public Ask(Line question, List<String> choices, List<Integer> ends, List<Line> replies) {
            this(question, choices, ends, replies, "");
        }

        static final StreamCodec<FriendlyByteBuf, Ask> CODEC = StreamCodec.composite(
                Line.CODEC, Ask::question, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Ask::choices,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Ask::ends, Line.CODEC.apply(ByteBufCodecs.list()), Ask::replies,
                ByteBufCodecs.STRING_UTF8, Ask::answerTo, Ask::new);
    }

    public static final Type<DialoguePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "dialogue"));
    public static final StreamCodec<FriendlyByteBuf, DialoguePayload> STREAM_CODEC = StreamCodec.composite(
            Line.CODEC.apply(ByteBufCodecs.list()), DialoguePayload::lines, ByteBufCodecs.optional(Ask.CODEC), DialoguePayload::ask,
            DialoguePayload::new);

    /** Set by the client code. */
    public static BiConsumer<List<Line>, Optional<Ask>> clientHandler = (lines, ask) -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.accept(payload.lines(), payload.ask()));
    }
}
